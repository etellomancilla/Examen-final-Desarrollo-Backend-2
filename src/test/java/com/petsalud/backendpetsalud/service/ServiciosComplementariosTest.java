package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Servicios de apoyo: inventario de productos, notificaciones y recompensas. */
@DisplayName("Servicios complementarios")
class ServiciosComplementariosTest {

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("ProductoService - inventario y categorías")
    class ProductoServiceTest {
        @Mock private ProductoRepository productoRepository;
        @InjectMocks private ProductoServiceImpl productoService;

        @Test
        @DisplayName("Agrega un producto nuevo; error si el nombre ya existe")
        void agregar() {
            Producto p = DatosPrueba.producto(null, "Pipeta", "9990", 20);
            when(productoRepository.findByNombre("Pipeta")).thenReturn(Optional.empty());
            when(productoRepository.save(p)).thenReturn(p);
            assertThat(productoService.agregarProducto(p)).isEqualTo(p);

            when(productoRepository.findByNombre("Pipeta")).thenReturn(Optional.of(p));
            assertThatThrownBy(() -> productoService.agregarProducto(p)).hasMessage("El producto ya existe");
        }

        @Test
        @DisplayName("Actualiza un producto; error si no existe")
        void actualizar() {
            Producto existente = DatosPrueba.producto(1L, "Pipeta", "9990", 20);
            Producto cambios = DatosPrueba.producto(null, "Pipeta XL", "12990", 5);
            when(productoRepository.findById(1L)).thenReturn(Optional.of(existente));
            when(productoRepository.save(existente)).thenReturn(existente);

            Producto r = productoService.actualizarProducto(1L, cambios);
            assertThat(r.getNombre()).isEqualTo("Pipeta XL");
            assertThat(r.getStock()).isEqualTo(5);

            when(productoRepository.findById(2L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> productoService.actualizarProducto(2L, cambios)).isInstanceOf(RecursoNoEncontradoException.class);
        }

        @Test
        @DisplayName("Listados: todos, por categoría y alerta de stock bajo")
        void listados() {
            Producto p = DatosPrueba.producto(1L, "Pipeta", "9990", 2);
            when(productoRepository.findAll()).thenReturn(List.of(p));
            when(productoRepository.findByCategoria("Alimentos")).thenReturn(List.of(p));
            when(productoRepository.findByStockLessThan(5)).thenReturn(List.of(p));
            when(productoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThat(productoService.listarProductos()).containsExactly(p);
            assertThat(productoService.listarProductosPorCategoria("Alimentos")).containsExactly(p);
            assertThat(productoService.listarProductosConStockBajo(5)).allMatch(x -> x.requiereReabastecimiento(5));
            assertThat(productoService.obtenerProductoPorId(1L)).contains(p);
            productoService.eliminarProducto(1L);
            verify(productoRepository).deleteById(1L);
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("NotificacionService - recordatorios y promociones")
    class NotificacionServiceTest {
        @Mock private NotificacionRepository notificacionRepository;
        @Mock private UsuarioRepository usuarioRepository;
        @InjectMocks private NotificacionServiceImpl notificacionService;

        @Test
        @DisplayName("Envía una notificación no leída al usuario; error si el usuario no existe")
        void enviar() {
            when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));
            when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

            Notificacion n = notificacionService.enviarNotificacion(1L,
                    Notificacion.builder().mensaje("Recordatorio: cita mañana").tipo("Recordatorio").build());
            assertThat(n.getLeida()).isFalse();
            assertThat(n.getFecha()).isNotNull();
            assertThat(n.getUsuario().getEmail()).isEqualTo(DatosPrueba.EMAIL_CLIENTE);

            when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> notificacionService.enviarNotificacion(9L, new Notificacion()))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }

        @Test
        @DisplayName("Marca como leída, lista, consulta y elimina")
        void ciclo() {
            Notificacion n = Notificacion.builder().id(1L).leida(false).build();
            when(notificacionRepository.findById(1L)).thenReturn(Optional.of(n));
            when(notificacionRepository.findByUsuarioId(1L)).thenReturn(List.of(n));
            when(notificacionRepository.findByLeidaFalseAndUsuarioId(1L)).thenReturn(List.of(n));

            assertThat(notificacionService.listarNotificacionesNoLeidas(1L)).containsExactly(n);
            notificacionService.marcarComoLeida(1L);
            assertThat(n.getLeida()).isTrue();
            verify(notificacionRepository).save(n);
            assertThat(notificacionService.listarNotificacionesPorUsuario(1L)).hasSize(1);
            assertThat(notificacionService.obtenerNotificacionPorId(1L)).contains(n);
            notificacionService.eliminarNotificacion(1L);
            verify(notificacionRepository).deleteById(1L);
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("RecompensaService - programa de puntos")
    class RecompensaServiceTest {
        @Mock private RecompensaRepository recompensaRepository;
        @Mock private UsuarioRepository usuarioRepository;
        @InjectMocks private RecompensaServiceImpl recompensaService;

        @Test
        @DisplayName("Agrega puntos al usuario; error si el usuario no existe")
        void agregar() {
            when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));
            when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

            Recompensa r = recompensaService.agregarRecompensa(1L, Recompensa.builder().puntos(50).build());
            assertThat(r.getUsuario()).isNotNull();
            assertThat(r.getFecha()).isNotNull();

            when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> recompensaService.agregarRecompensa(9L, new Recompensa()))
                    .isInstanceOf(RecursoNoEncontradoException.class);
        }

        @Test
        @DisplayName("Lista, consulta y elimina recompensas")
        void consultas() {
            Recompensa r = Recompensa.builder().id(1L).puntos(10).build();
            when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(r));
            when(recompensaRepository.findById(1L)).thenReturn(Optional.of(r));
            assertThat(recompensaService.listarRecompensasPorUsuario(1L)).containsExactly(r);
            assertThat(recompensaService.obtenerRecompensaPorId(1L)).contains(r);
            recompensaService.eliminarRecompensa(1L);
            verify(recompensaRepository).deleteById(1L);
        }
    }
}
