package com.petsalud.clinica.service;

import com.petsalud.clinica.Datos;
import com.petsalud.clinica.cliente.FidelizacionCliente;
import com.petsalud.clinica.cliente.UsuariosCliente;
import com.petsalud.clinica.dto.CitaRequest;
import com.petsalud.clinica.dto.Disponibilidad;
import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import com.petsalud.clinica.entity.TipoServicio;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.common.pruebas.ComoUsuarioFactory;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.common.web.ServicioNoDisponibleException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CitaService - agenda según disponibilidad, estados y puntos por servicios")
class CitaServiceTest {

    @Mock private CitaRepository repo;
    @Mock private UsuariosCliente usuarios;
    @Mock private FidelizacionCliente fidelizacion;
    private CitaService service;

    @BeforeEach
    void preparar() {
        service = new CitaService(repo, usuarios, fidelizacion, Datos.reloj());
        ComoUsuarioFactory.iniciarSesion(3L, "RECEPCIONISTA");
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private CitaRequest solicitud(LocalDateTime cuando, TipoServicio servicio) {
        return new CitaRequest(1L, 2L, 1L, cuando, servicio, "Control anual");
    }

    @Nested
    @DisplayName("Agendar")
    class Agendar {

        @Test
        @DisplayName("Agenda en un bloque libre; el dueño se toma de ms-usuarios, no del cuerpo")
        void agendaOk() {
            when(usuarios.mascota(1L)).thenReturn(Datos.firulais());
            when(usuarios.usuario(2L)).thenReturn(Datos.veterinario());
            when(repo.findByVeterinarioIdAndEstadoAndFechaHoraBetween(eq(2L), eq(EstadoCita.AGENDADA), any(), any()))
                    .thenReturn(List.of(Datos.cita(9L, EstadoCita.AGENDADA)));
            when(repo.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

            Cita c = service.agendar(solicitud(Datos.MARTES.atTime(10, 30), TipoServicio.VACUNACION));

            assertThat(c.getClienteId()).isEqualTo(5L);
            assertThat(c.getEstado()).isEqualTo(EstadoCita.AGENDADA);
            assertThat(c.fin()).isEqualTo(Datos.MARTES.atTime(11, 0));
        }

        @Test
        @DisplayName("Faltan datos obligatorios o el motivo -> 400")
        void faltanDatos() {
            assertThatThrownBy(() -> service.agendar(new CitaRequest(null, 2L, 1L, Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL, "x")))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.agendar(new CitaRequest(1L, null, 1L, Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL, "x")))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.agendar(new CitaRequest(1L, 2L, 1L, Datos.MARTES.atTime(10, 0), null, "x")))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.agendar(new CitaRequest(1L, 2L, 1L, Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL, " ")))
                    .hasMessageContaining("motivo");
            assertThatThrownBy(() -> service.agendar(new CitaRequest(1L, 2L, 1L, Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL, null)))
                    .hasMessageContaining("motivo");
            verifyNoInteractions(usuarios, repo);
        }

        @Test
        @DisplayName("Fecha pasada o nula -> 400")
        void fechaPasada() {
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.AHORA.minusHours(1), TipoServicio.CONTROL))).hasMessageContaining("futura");
            assertThatThrownBy(() -> service.agendar(solicitud(null, TipoServicio.CONTROL))).hasMessageContaining("futura");
        }

        @Test
        @DisplayName("Fuera de horario: domingo, antes de las 09:00 o un servicio que termina después de las 18:00 -> 400")
        void fueraDeHorario() {
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.DOMINGO.atTime(10, 0), TipoServicio.CONTROL))).hasMessageContaining("horario");
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(8, 30), TipoServicio.CONTROL))).hasMessageContaining("horario");
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(17, 0), TipoServicio.CIRUGIA))).hasMessageContaining("horario");
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(23, 30), TipoServicio.CIRUGIA))).hasMessageContaining("horario");
        }

        @Test
        @DisplayName("Un CLIENTE no puede agendar para la mascota de otro -> 403")
        void clienteAjeno() {
            ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
            when(usuarios.mascota(1L)).thenReturn(Datos.firulais());
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL)))
                    .isInstanceOf(AccessDeniedException.class);
            verify(repo, never()).save(any());
        }

        @Test
        @DisplayName("El profesional debe ser un veterinario activo -> 400")
        void noEsVeterinario() {
            when(usuarios.mascota(1L)).thenReturn(Datos.firulais());
            when(usuarios.usuario(2L)).thenReturn(new UsuarioResumen(2L, "r@p.cl", "R", "S", "RECEPCIONISTA", true, false));
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL))).hasMessageContaining("veterinario");
            when(usuarios.usuario(2L)).thenReturn(new UsuarioResumen(2L, "v@p.cl", "V", "S", "VETERINARIO", false, false));
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL))).hasMessageContaining("veterinario");
        }

        @Test
        @DisplayName("Superposición con otra cita del veterinario -> 409")
        void superposicion() {
            ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
            when(usuarios.mascota(1L)).thenReturn(new MascotaResumen(1L, "Firulais", "Perro", 5L));
            when(usuarios.usuario(2L)).thenReturn(Datos.veterinario());
            when(repo.findByVeterinarioIdAndEstadoAndFechaHoraBetween(eq(2L), eq(EstadoCita.AGENDADA), any(), any()))
                    .thenReturn(List.of(Datos.cita(9L, EstadoCita.AGENDADA)));
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(9, 30), TipoServicio.PELUQUERIA)))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Si ms-usuarios no responde, el error se propaga como 503 y no se guarda nada")
        void usuariosCaido() {
            when(usuarios.mascota(1L)).thenThrow(new ServicioNoDisponibleException("ms-usuarios no disponible", null));
            assertThatThrownBy(() -> service.agendar(solicitud(Datos.MARTES.atTime(10, 0), TipoServicio.CONTROL)))
                    .isInstanceOf(ServicioNoDisponibleException.class);
            verify(repo, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Disponibilidad")
    class Disponibilidades {

        @Test
        @DisplayName("Descuenta los bloques ocupados según la duración de cada cita")
        void descuentaOcupados() {
            Cita cirugia = Datos.cita(9L, EstadoCita.AGENDADA);
            cirugia.setTipoServicio(TipoServicio.CIRUGIA);
            when(repo.findByVeterinarioIdAndEstadoAndFechaHoraBetween(eq(2L), eq(EstadoCita.AGENDADA), any(), any())).thenReturn(List.of(cirugia));
            Disponibilidad d = service.disponibilidad(2L, Datos.MARTES);
            assertThat(d.bloquesLibres()).hasSize(14).contains("09:00", "09:30", "12:00", "17:30").doesNotContain("10:00", "11:30");
        }

        @Test
        @DisplayName("Hoy solo ofrece bloques futuros; el domingo no hay atención; la fecha es obligatoria")
        void casosBorde() {
            when(repo.findByVeterinarioIdAndEstadoAndFechaHoraBetween(any(), any(), any(), any())).thenReturn(List.of());
            assertThat(service.disponibilidad(2L, Datos.AHORA.toLocalDate()).bloquesLibres()).hasSize(18);
            assertThat(service.disponibilidad(2L, Datos.DOMINGO).bloquesLibres()).isEmpty();
            assertThat(service.disponibilidad(2L, Datos.AHORA.toLocalDate().minusDays(1)).bloquesLibres()).isEmpty();
            assertThatThrownBy(() -> service.disponibilidad(2L, null)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Estados y puntos")
    class Estados {

        @Test
        @DisplayName("Completar acredita los puntos del servicio con referencia idempotente cita-N")
        void completarAcredita() {
            when(repo.findById(1L)).thenReturn(Optional.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(repo.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));
            Cita c = service.cambiarEstado(1L, "completada");
            assertThat(c.getEstado()).isEqualTo(EstadoCita.COMPLETADA);
            assertThat(c.isPuntosAcreditados()).isTrue();
            verify(fidelizacion).acreditarPuntos(5L, 50, "Puntos por servicio: CONSULTA_GENERAL", "cita-1");
        }

        @Test
        @DisplayName("Si ms-fidelizacion está caído la cita se completa igual y los puntos quedan pendientes")
        void fidelizacionCaida() {
            when(repo.findById(1L)).thenReturn(Optional.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(repo.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));
            doThrow(new ServicioNoDisponibleException("caído", null)).when(fidelizacion).acreditarPuntos(any(), anyInt(), any(), any());
            Cita c = service.cambiarEstado(1L, "COMPLETADA");
            assertThat(c.getEstado()).isEqualTo(EstadoCita.COMPLETADA);
            assertThat(c.isPuntosAcreditados()).isFalse();
        }

        @Test
        @DisplayName("Cancelar no acredita puntos; una cita cerrada no cambia -> 409")
        void cancelar() {
            when(repo.findById(1L)).thenReturn(Optional.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(repo.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));
            assertThat(service.cancelar(1L).getEstado()).isEqualTo(EstadoCita.CANCELADA);
            assertThatThrownBy(() -> service.cambiarEstado(1L, "COMPLETADA")).isInstanceOf(IllegalStateException.class);
            verifyNoInteractions(fidelizacion);
        }

        @Test
        @DisplayName("Un VETERINARIO no cancela citas -> 403")
        void veterinarioNoCancela() {
            ComoUsuarioFactory.iniciarSesion(2L, "VETERINARIO");
            when(repo.findById(1L)).thenReturn(Optional.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            assertThatThrownBy(() -> service.cancelar(1L)).isInstanceOf(AccessDeniedException.class);
        }

        @Test
        @DisplayName("Cita inexistente -> 404; cita de otro cliente -> 403")
        void obtener() {
            when(repo.findById(99L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.obtener(99L)).isInstanceOf(RecursoNoEncontradoException.class);
            ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
            when(repo.findById(1L)).thenReturn(Optional.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            assertThatThrownBy(() -> service.obtener(1L)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Nested
    @DisplayName("Consultas y reporte")
    class Consultas {

        @Test
        @DisplayName("Un CLIENTE solo consulta las citas de sus mascotas y las suyas")
        void consultasCliente() {
            ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
            when(usuarios.mascota(1L)).thenReturn(Datos.firulais());
            when(repo.findByMascotaIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(repo.findByClienteIdOrderByFechaHoraDesc(5L)).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            assertThat(service.deMascota(1L)).hasSize(1);
            assertThat(service.deCliente(5L)).hasSize(1);
            assertThatThrownBy(() -> service.deCliente(6L)).isInstanceOf(AccessDeniedException.class);
            when(usuarios.mascota(3L)).thenReturn(new MascotaResumen(3L, "Toby", "Perro", 6L));
            assertThatThrownBy(() -> service.deMascota(3L)).isInstanceOf(AccessDeniedException.class);
        }

        @Test
        @DisplayName("El personal consulta todas, por veterinario, por mascota y por rango de fechas")
        void consultasPersonal() {
            when(repo.findAll()).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(repo.findByVeterinarioIdOrderByFechaHoraAsc(2L)).thenReturn(List.of());
            when(repo.findByMascotaIdOrderByFechaHoraDesc(1L)).thenReturn(List.of());
            when(repo.findByFechaHoraBetweenOrderByFechaHoraAsc(any(), any())).thenReturn(List.of());
            assertThat(service.todas()).hasSize(1);
            assertThat(service.deVeterinario(2L)).isEmpty();
            assertThat(service.deMascota(1L)).isEmpty();
            assertThat(service.entreFechas(Datos.AHORA, Datos.AHORA.plusDays(7))).isEmpty();
            verifyNoInteractions(usuarios);
        }

        @Test
        @DisplayName("Rango de fechas inválido -> 400")
        void rangoInvalido() {
            assertThatThrownBy(() -> service.entreFechas(Datos.AHORA, Datos.AHORA.minusDays(1))).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.entreFechas(null, Datos.AHORA)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.entreFechas(Datos.AHORA, null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Reporte de servicios más solicitados")
        void reporte() {
            when(repo.contarPorServicio()).thenReturn(List.of(new Object[]{TipoServicio.VACUNACION, 7L}, new Object[]{TipoServicio.CONTROL, 3L}));
            assertThat(service.serviciosMasSolicitados()).extracting("servicio", "citas")
                    .containsExactly(tuple("VACUNACION", 7L), tuple("CONTROL", 3L));
        }
    }
}
