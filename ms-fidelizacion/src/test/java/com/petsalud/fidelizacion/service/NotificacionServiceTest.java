package com.petsalud.fidelizacion.service;

import com.petsalud.common.pruebas.ComoUsuarioFactory;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.fidelizacion.cliente.UsuariosCliente;
import com.petsalud.fidelizacion.dto.UsuarioResumen;
import com.petsalud.fidelizacion.entity.Campania;
import com.petsalud.fidelizacion.entity.Notificacion;
import com.petsalud.fidelizacion.entity.TipoNotificacion;
import com.petsalud.fidelizacion.repository.CampaniaRepository;
import com.petsalud.fidelizacion.repository.NotificacionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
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
@DisplayName("NotificacionService - envíos, campañas con derecho de oposición y control por dueño")
class NotificacionServiceTest {

    @Mock private NotificacionRepository notificaciones;
    @Mock private CampaniaRepository campanias;
    @Mock private UsuariosCliente usuarios;
    @InjectMocks private NotificacionService service;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private UsuarioResumen cliente(long id) {
        return new UsuarioResumen(id, "c" + id + "@mail.cl", "C", "X", "CLIENTE", true, true);
    }

    @Test
    @DisplayName("Envía una notificación no leída; error sin destinatario, tipo o título")
    void enviar() {
        when(notificaciones.save(any(Notificacion.class))).thenAnswer(i -> i.getArgument(0));
        Notificacion n = service.enviar(5L, TipoNotificacion.RECORDATORIO_SALUD, "Vacuna", "Refuerzo antirrábica");
        assertThat(n.isLeida()).isFalse();
        assertThat(n.getFecha()).isNotNull();
        assertThatThrownBy(() -> service.enviar(null, TipoNotificacion.EVENTO, "t", "m")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.enviar(5L, null, "t", "m")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.enviar(5L, TipoNotificacion.EVENTO, " ", "m")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Campaña comercial (adopción): solo a clientes que aceptan promociones; crea una notificación por cliente")
    void campaniaComercial() {
        when(usuarios.clientes(true)).thenReturn(List.of(cliente(5)));
        when(campanias.save(any(Campania.class))).thenAnswer(i -> { Campania c = i.getArgument(0); c.setId(2L); return c; });
        Campania c = service.crearCampania(TipoNotificacion.CAMPANIA_ADOPCION, "Jornada de adopción", "Sábado 20");
        assertThat(c.getDestinatarios()).isEqualTo(1);
        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificaciones).save(captor.capture());
        assertThat(captor.getValue().getCampaniaId()).isEqualTo(2L);
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(5L);
        verify(usuarios, never()).clientes(false);
    }

    @Test
    @DisplayName("Campaña de salud (no comercial): llega a todos los clientes activos; error sin título")
    void campaniaSalud() {
        when(usuarios.clientes(false)).thenReturn(List.of(cliente(5), cliente(6)));
        when(campanias.save(any(Campania.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.crearCampania(TipoNotificacion.RECORDATORIO_SALUD, "Vacunación antirrábica", "m").getDestinatarios()).isEqualTo(2);
        verify(notificaciones, times(2)).save(any(Notificacion.class));
        assertThatThrownBy(() -> service.crearCampania(null, "t", "m")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.crearCampania(TipoNotificacion.EVENTO, null, "m")).isInstanceOf(IllegalArgumentException.class);
        assertThat(service.campanias()).isEmpty();
    }

    @Test
    @DisplayName("Un CLIENTE ve y marca como leídas solo sus notificaciones")
    void controlPorDueno() {
        Notificacion propia = Notificacion.builder().id(1L).usuarioId(5L).build();
        when(notificaciones.findById(1L)).thenReturn(Optional.of(propia));
        when(notificaciones.save(propia)).thenReturn(propia);
        when(notificaciones.findByUsuarioIdOrderByFechaDesc(5L)).thenReturn(List.of(propia));
        when(notificaciones.findByUsuarioIdAndLeidaFalseOrderByFechaDesc(5L)).thenReturn(List.of());

        ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
        assertThat(service.deUsuario(5L, false)).hasSize(1);
        assertThat(service.deUsuario(5L, true)).isEmpty();
        assertThat(service.marcarLeida(1L).isLeida()).isTrue();

        ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
        assertThatThrownBy(() -> service.obtener(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.deUsuario(5L, false)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Eliminar existente; 404 si no existe")
    void eliminar() {
        when(notificaciones.existsById(1L)).thenReturn(true);
        when(notificaciones.existsById(2L)).thenReturn(false);
        when(notificaciones.findById(3L)).thenReturn(Optional.empty());
        service.eliminar(1L);
        verify(notificaciones).deleteById(1L);
        assertThatThrownBy(() -> service.eliminar(2L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.obtener(3L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThat(TipoNotificacion.SISTEMA.esComercial()).isFalse();
        assertThat(TipoNotificacion.PROMOCION.esComercial()).isTrue();
    }
}
