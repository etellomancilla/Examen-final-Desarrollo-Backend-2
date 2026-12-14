package com.petsalud.clinica.controller;

import com.petsalud.clinica.Datos;
import com.petsalud.clinica.dto.CitaRequest;
import com.petsalud.clinica.dto.Disponibilidad;
import com.petsalud.clinica.dto.ExpedienteRequest;
import com.petsalud.clinica.dto.ResumenRecordatorios;
import com.petsalud.clinica.dto.ServicioDemandado;
import com.petsalud.clinica.entity.*;
import com.petsalud.clinica.hateoas.ClinicaAssembler;
import com.petsalud.clinica.security.SecurityConfig;
import com.petsalud.clinica.service.CitaService;
import com.petsalud.clinica.service.ExpedienteService;
import com.petsalud.clinica.service.RecordatorioService;
import com.petsalud.common.pruebas.ComoUsuario;
import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {CitaController.class, ExpedienteController.class})
@Import({SecurityConfig.class, JwtService.class, RespuestasSeguridadJson.class, ClinicaAssembler.class})
@DisplayName("ms-clinica: seguridad por rol, errores y enlaces HATEOAS según estado")
class ClinicaWebTest {

    private static final String CITA_JSON = """
            {"mascotaId":1,"veterinarioId":2,"sucursalId":1,"fechaHora":"2026-12-15T10:00:00","tipoServicio":"CONSULTA_GENERAL","motivo":"Control"}""";

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;
    @MockBean private CitaService citas;
    @MockBean private ExpedienteService expedientes;
    @MockBean private RecordatorioService recordatorios;

    @Nested
    @DisplayName("Autenticación")
    class Autenticacion {
        @Test
        @DisplayName("Sin token -> 401 con WWW-Authenticate; con un JWT válido entra")
        void sinToken() throws Exception {
            mvc.perform(get("/api/citas")).andExpect(status().isUnauthorized()).andExpect(header().exists("WWW-Authenticate"));
            when(citas.todas()).thenReturn(List.of());
            mvc.perform(get("/api/citas").header("Authorization", "Bearer " + jwt.generarToken(3L, "recepcion@petsalud.cl", "RECEPCIONISTA")))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Token manipulado -> 401")
        void tokenInvalido() throws Exception {
            mvc.perform(get("/api/citas").header("Authorization", "Bearer abc.def.ghi")).andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("/api/citas")
    class Citas {
        @Test
        @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
        @DisplayName("RECEPCIONISTA lista citas: puede cancelar pero no completar; enlaces a la mascota vía gateway")
        void recepcionLista() throws Exception {
            when(citas.todas()).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            mvc.perform(get("/api/citas")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.citas[0]._links.mascota.href").value("http://localhost/api/mascotas/1"))
                    .andExpect(jsonPath("$._embedded.citas[0]._links.sucursal.href").value("http://localhost/api/sucursales/1"))
                    .andExpect(jsonPath("$._embedded.citas[0]._links.cancelar").exists())
                    .andExpect(jsonPath("$._embedded.citas[0]._links.agenda-veterinario").exists())
                    .andExpect(jsonPath("$._embedded.citas[0]._links.completar").doesNotExist())
                    .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas"));
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE no lista todas las citas ni cambia estados -> 403")
        void clienteRestringido() throws Exception {
            mvc.perform(get("/api/citas")).andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
            mvc.perform(put("/api/citas/1/estado").param("estado", "COMPLETADA")).andExpect(status().isForbidden());
            mvc.perform(get("/api/citas/veterinario/2")).andExpect(status().isForbidden());
            mvc.perform(get("/api/reportes/servicios-mas-solicitados")).andExpect(status().isForbidden());
            verifyNoInteractions(citas);
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE agenda -> 201 con Location; su cita trae enlace para cancelar")
        void clienteAgenda() throws Exception {
            when(citas.agendar(any(CitaRequest.class))).thenReturn(Datos.cita(7L, EstadoCita.AGENDADA));
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(CITA_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/citas/7")))
                    .andExpect(jsonPath("$._links.cancelar").exists())
                    .andExpect(jsonPath("$._links.historial-clinico.href").value("http://localhost/api/expedientes/mascota/1{?tipo}"))
                    .andExpect(jsonPath("$._links.historial-clinico.templated").value(true))
                    .andExpect(jsonPath("$._links.agenda-veterinario").doesNotExist());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("Horario ocupado -> 409; fuera de horario -> 400; JSON inválido -> 400")
        void erroresAgenda() throws Exception {
            when(citas.agendar(any())).thenThrow(new IllegalStateException("El veterinario ya tiene una cita en ese horario"));
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(CITA_JSON))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje").value("El veterinario ya tiene una cita en ese horario"));
            reset(citas);
            when(citas.agendar(any())).thenThrow(new IllegalArgumentException("Fuera del horario de atención"));
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(CITA_JSON)).andExpect(status().isBadRequest());
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("{\"fechaHora\":\"mañana\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @ComoUsuario(id = 2, rol = "VETERINARIO")
        @DisplayName("VETERINARIO: ve completar y registrar-atencion; al completar aparece el enlace a los puntos del cliente")
        void veterinarioCompleta() throws Exception {
            when(citas.obtener(1L)).thenReturn(Datos.cita(1L, EstadoCita.AGENDADA));
            mvc.perform(get("/api/citas/1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.completar.href").value("http://localhost/api/citas/1/estado?estado=COMPLETADA"))
                    .andExpect(jsonPath("$._links.registrar-atencion.href").value("http://localhost/api/expedientes"))
                    .andExpect(jsonPath("$._links.cancelar").doesNotExist());
            Cita completada = Datos.cita(1L, EstadoCita.COMPLETADA);
            completada.setPuntosAcreditados(true);
            when(citas.cambiarEstado(1L, "COMPLETADA")).thenReturn(completada);
            mvc.perform(put("/api/citas/1/estado").param("estado", "COMPLETADA")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puntosAcreditados").value(true))
                    .andExpect(jsonPath("$._links.puntos-cliente.href").value("http://localhost/api/recompensas/usuario/5/saldo"))
                    .andExpect(jsonPath("$._links.completar").doesNotExist());
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(CITA_JSON)).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("Cancelar -> 200; cita inexistente -> 404; las citas de una cita cancelada no ofrecen acciones")
        void cancelar() throws Exception {
            when(citas.cancelar(1L)).thenReturn(Datos.cita(1L, EstadoCita.CANCELADA));
            mvc.perform(delete("/api/citas/1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("CANCELADA")).andExpect(jsonPath("$._links.cancelar").doesNotExist());
            when(citas.obtener(99L)).thenThrow(new RecursoNoEncontradoException("Cita no encontrada"));
            mvc.perform(get("/api/citas/99")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE consulta sus citas, las de su mascota y la disponibilidad con enlace para agendar")
        void consultasCliente() throws Exception {
            when(citas.deCliente(5L)).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(citas.deMascota(1L)).thenReturn(List.of());
            when(citas.disponibilidad(2L, Datos.MARTES)).thenReturn(new Disponibilidad(2L, Datos.MARTES, List.of("09:00", "09:30")));
            mvc.perform(get("/api/citas/cliente/5")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.citas").isArray());
            mvc.perform(get("/api/citas/mascota/1")).andExpect(status().isOk());
            mvc.perform(get("/api/veterinarios/2/disponibilidad").param("fecha", "2026-12-15")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.bloquesLibres[1]").value("09:30"))
                    .andExpect(jsonPath("$._links.agendar-cita.href").value("http://localhost/api/citas"))
                    .andExpect(jsonPath("$._links.dia-siguiente.href").value("http://localhost/api/veterinarios/2/disponibilidad?fecha=2026-12-16"));
            mvc.perform(get("/api/veterinarios/2/disponibilidad").param("fecha", "15-12-2026")).andExpect(status().isBadRequest());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN: agenda del veterinario, rango de fechas y reporte de servicios más solicitados")
        void admin() throws Exception {
            when(citas.deVeterinario(2L)).thenReturn(List.of(Datos.cita(1L, EstadoCita.AGENDADA)));
            when(citas.entreFechas(any(), any())).thenReturn(List.of());
            when(citas.serviciosMasSolicitados()).thenReturn(List.of(new ServicioDemandado("VACUNACION", 7)));
            mvc.perform(get("/api/citas/veterinario/2")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.disponibilidad-hoy").exists())
                    .andExpect(jsonPath("$._embedded.citas[0]._links.completar").exists());
            mvc.perform(get("/api/citas/entre-fechas").param("inicio", "2026-12-01T00:00:00").param("fin", "2026-12-31T23:59:59"))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/reportes/servicios-mas-solicitados")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.servicios[0].citas").value(7));
        }
    }

    @Nested
    @DisplayName("/api/expedientes")
    class Expedientes {

        private static final String VACUNA_JSON = """
                {"mascotaId":1,"tipo":"VACUNACION","descripcion":"Antirrábica","proximoControl":"2027-12-15","citaId":1}""";

        @Test
        @ComoUsuario(id = 2, rol = "VETERINARIO")
        @DisplayName("VETERINARIO registra una atención -> 201 con enlaces a mascota, historial y cita")
        void veterinarioRegistra() throws Exception {
            when(expedientes.registrar(any(ExpedienteRequest.class))).thenReturn(Datos.vacuna(4L));
            mvc.perform(post("/api/expedientes").contentType(MediaType.APPLICATION_JSON).content(VACUNA_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/expedientes/4")))
                    .andExpect(jsonPath("$._links.cita.href").value("http://localhost/api/citas/1"))
                    .andExpect(jsonPath("$._links.historial-vacunacion.href").value("http://localhost/api/expedientes/mascota/1?tipo=VACUNACION"))
                    .andExpect(jsonPath("$._links.auditoria").doesNotExist())
                    .andExpect(jsonPath("$.clienteId").doesNotExist());
            when(expedientes.todos()).thenReturn(List.of());
            mvc.perform(get("/api/expedientes")).andExpect(status().isOk());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN no firma registros médicos (solo VETERINARIO) pero elimina, audita y ejecuta recordatorios")
        void admin() throws Exception {
            mvc.perform(post("/api/expedientes").contentType(MediaType.APPLICATION_JSON).content(VACUNA_JSON)).andExpect(status().isForbidden());
            ExpedienteMedico consulta = ExpedienteMedico.builder().id(5L).mascotaId(1L).tipo(TipoRegistroClinico.CONSULTA).build();
            when(expedientes.obtener(5L)).thenReturn(consulta);
            mvc.perform(get("/api/expedientes/5")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.auditoria.href").value("http://localhost/api/auditoria/expedientes?mascotaId=1"))
                    .andExpect(jsonPath("$._links.cita").doesNotExist());
            mvc.perform(delete("/api/expedientes/5")).andExpect(status().isNoContent());
            verify(expedientes).eliminar(5L);
            when(expedientes.auditoria(1L)).thenReturn(List.of(AuditoriaAcceso.builder().id(1L).mascotaId(1L).usuarioId(5L)
                    .rol("CLIENTE").accion(AuditoriaAcceso.Accion.LECTURA).fecha(Datos.AHORA).build()));
            mvc.perform(get("/api/auditoria/expedientes").param("mascotaId", "1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.accesos[0].accion").value("LECTURA"));
            when(recordatorios.ejecutar()).thenReturn(new ResumenRecordatorios(2, 1, 0));
            mvc.perform(post("/api/recordatorios/ejecutar")).andExpect(status().isOk()).andExpect(jsonPath("$.citasRecordadas").value(2));
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE ve el historial de su mascota filtrado por tipo, pero no lista todo, no audita ni elimina")
        void cliente() throws Exception {
            when(expedientes.historial(1L, TipoRegistroClinico.VACUNACION)).thenReturn(List.of(Datos.vacuna(4L)));
            mvc.perform(get("/api/expedientes/mascota/1").param("tipo", "VACUNACION")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.expedientes[0].tipo").value("VACUNACION"))
                    .andExpect(jsonPath("$._links.citas-mascota").exists());
            mvc.perform(get("/api/expedientes/mascota/1").param("tipo", "RAYOS")).andExpect(status().isBadRequest());
            mvc.perform(get("/api/expedientes")).andExpect(status().isForbidden());
            mvc.perform(get("/api/auditoria/expedientes")).andExpect(status().isForbidden());
            mvc.perform(delete("/api/expedientes/4")).andExpect(status().isForbidden());
            mvc.perform(post("/api/recordatorios/ejecutar")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
        @DisplayName("RECEPCIONISTA no accede a datos médicos -> 403")
        void recepcion() throws Exception {
            mvc.perform(get("/api/expedientes/mascota/1")).andExpect(status().isForbidden());
            mvc.perform(get("/api/expedientes/1")).andExpect(status().isForbidden());
            verifyNoInteractions(expedientes);
        }
    }
}
