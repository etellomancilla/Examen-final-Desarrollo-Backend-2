package com.petsalud.clinica.service;

import com.petsalud.clinica.Datos;
import com.petsalud.clinica.cliente.UsuariosCliente;
import com.petsalud.clinica.dto.ExpedienteRequest;
import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.entity.AuditoriaAcceso;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.TipoRegistroClinico;
import com.petsalud.clinica.repository.AuditoriaAccesoRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import com.petsalud.common.pruebas.ComoUsuarioFactory;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExpedienteService - historial médico con control de acceso y auditoría (Ley 21.719)")
class ExpedienteServiceTest {

    @Mock private ExpedienteMedicoRepository repo;
    @Mock private AuditoriaAccesoRepository auditoria;
    @Mock private UsuariosCliente usuarios;
    private ExpedienteService service;

    @BeforeEach
    void preparar() {
        service = new ExpedienteService(repo, auditoria, usuarios, Datos.reloj());
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private ExpedienteRequest vacuna() {
        return new ExpedienteRequest(1L, TipoRegistroClinico.VACUNACION, "Antirrábica", null, null, null, Datos.MARTES.plusYears(1), 1L);
    }

    private AuditoriaAcceso ultimaAuditoria() {
        ArgumentCaptor<AuditoriaAcceso> a = ArgumentCaptor.forClass(AuditoriaAcceso.class);
        verify(auditoria, atLeastOnce()).save(a.capture());
        return a.getValue();
    }

    @Test
    @DisplayName("Registrar: lo firma el veterinario autenticado, el dueño viene de ms-usuarios y queda auditado")
    void registrar() {
        ComoUsuarioFactory.iniciarSesion(2L, "VETERINARIO");
        when(usuarios.mascota(1L)).thenReturn(Datos.firulais());
        when(repo.save(any(ExpedienteMedico.class))).thenAnswer(i -> {
            ExpedienteMedico e = i.getArgument(0);
            e.setId(10L);
            return e;
        });

        ExpedienteMedico e = service.registrar(vacuna());

        assertThat(e.getVeterinarioId()).isEqualTo(2L);
        assertThat(e.getClienteId()).isEqualTo(5L);
        assertThat(e.getFecha()).isEqualTo(Datos.AHORA);
        AuditoriaAcceso a = ultimaAuditoria();
        assertThat(a.getAccion()).isEqualTo(AuditoriaAcceso.Accion.CREACION);
        assertThat(a.getExpedienteId()).isEqualTo(10L);
        assertThat(a.getRol()).isEqualTo("VETERINARIO");
    }

    @Test
    @DisplayName("Registro incompleto (vacuna sin próxima dosis, sin mascota) -> 400 sin consultar a ms-usuarios")
    void registroIncompleto() {
        ComoUsuarioFactory.iniciarSesion(2L, "VETERINARIO");
        assertThatThrownBy(() -> service.registrar(new ExpedienteRequest(1L, TipoRegistroClinico.VACUNACION, "x", null, null, null, null, null)))
                .hasMessageContaining("próxima dosis");
        assertThatThrownBy(() -> service.registrar(new ExpedienteRequest(null, TipoRegistroClinico.CONTROL, "x", "d", "t", null, null, null)))
                .hasMessageContaining("mascotaId");
        verifyNoInteractions(usuarios, repo);
    }

    @Test
    @DisplayName("Sin sesión no se puede firmar un registro")
    void sinSesion() {
        assertThatThrownBy(() -> service.registrar(vacuna())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("El dueño lee el registro de su mascota (derecho de acceso) y la lectura queda auditada")
    void duenoLee() {
        ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
        when(repo.findById(1L)).thenReturn(Optional.of(Datos.vacuna(1L)));
        assertThat(service.obtener(1L).getId()).isEqualTo(1L);
        assertThat(ultimaAuditoria().getAccion()).isEqualTo(AuditoriaAcceso.Accion.LECTURA);
    }

    @Test
    @DisplayName("Otro cliente o personal no clínico (recepción) no ven datos médicos -> 403 y no se audita lectura")
    void accesoDenegado() {
        when(repo.findById(1L)).thenReturn(Optional.of(Datos.vacuna(1L)));
        ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
        assertThatThrownBy(() -> service.obtener(1L)).isInstanceOf(AccessDeniedException.class);
        ComoUsuarioFactory.iniciarSesion(3L, "RECEPCIONISTA");
        assertThatThrownBy(() -> service.obtener(1L)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(auditoria);
    }

    @Test
    @DisplayName("Registro inexistente -> 404 (al leer y al eliminar)")
    void noExiste() {
        ComoUsuarioFactory.iniciarSesion(1L, "ADMIN");
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.eliminar(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Historial completo o filtrado por tipo; el cliente solo ve el de sus mascotas")
    void historial() {
        ComoUsuarioFactory.iniciarSesion(2L, "VETERINARIO");
        when(repo.findByMascotaIdOrderByFechaDesc(1L)).thenReturn(List.of(Datos.vacuna(1L), Datos.vacuna(2L)));
        when(repo.findByMascotaIdAndTipoOrderByFechaDesc(1L, TipoRegistroClinico.VACUNACION)).thenReturn(List.of(Datos.vacuna(1L)));
        assertThat(service.historial(1L, null)).hasSize(2);
        assertThat(service.historial(1L, TipoRegistroClinico.VACUNACION)).hasSize(1);
        verifyNoInteractions(usuarios);

        ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
        when(usuarios.mascota(1L)).thenReturn(new MascotaResumen(1L, "Firulais", "Perro", 5L));
        assertThatThrownBy(() -> service.historial(1L, null)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Eliminar queda auditado; la auditoría se consulta completa o por mascota")
    void eliminarYAuditoria() {
        ComoUsuarioFactory.iniciarSesion(1L, "ADMIN");
        when(repo.findById(1L)).thenReturn(Optional.of(Datos.vacuna(1L)));
        service.eliminar(1L);
        verify(repo).delete(any(ExpedienteMedico.class));
        assertThat(ultimaAuditoria().getAccion()).isEqualTo(AuditoriaAcceso.Accion.ELIMINACION);

        when(auditoria.findAllByOrderByFechaDesc()).thenReturn(List.of());
        when(auditoria.findByMascotaIdOrderByFechaDesc(1L)).thenReturn(List.of(new AuditoriaAcceso()));
        when(repo.findAll()).thenReturn(List.of(Datos.vacuna(1L)));
        assertThat(service.auditoria(null)).isEmpty();
        assertThat(service.auditoria(1L)).hasSize(1);
        assertThat(service.todos()).hasSize(1);
    }
}
