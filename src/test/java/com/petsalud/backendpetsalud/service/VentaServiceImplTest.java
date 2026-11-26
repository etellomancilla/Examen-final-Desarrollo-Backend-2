package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VentaService - transacciones, productos, stock y recompensas")
class VentaServiceImplTest {

    @Mock private VentaRepository ventaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ProductoRepository productoRepository;
    @Mock private RecompensaRepository recompensaRepository;
    @InjectMocks private VentaServiceImpl ventaService;

    private Usuario cliente;
    private Producto alimento;
    private Producto collar;

    @BeforeEach
    void setUp() {
        cliente = DatosPrueba.cliente();
        alimento = DatosPrueba.producto(1L, "Alimento Premium 3kg", "15990", 10);
        collar = DatosPrueba.producto(2L, "Collar antipulgas", "4990", 1);
    }

    private void ventaGuardadaConId() {
        when(ventaRepository.save(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(50L);
            return v;
        });
    }

    @Test
    @DisplayName("Registra la venta: asocia cliente y productos, calcula total y descuenta stock")
    void ventaExitosa() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(alimento, collar));
        ventaGuardadaConId();

        Venta venta = ventaService.realizarVenta(1L, List.of(1L, 2L));

        assertThat(venta.getUsuario()).isEqualTo(cliente);
        assertThat(venta.getProductos()).containsExactly(alimento, collar);
        assertThat(venta.getTotal()).isEqualByComparingTo("20980");
        assertThat(venta.getFecha()).isNotNull();
        assertThat(alimento.getStock()).isEqualTo(9);
        assertThat(collar.getStock()).isZero();
        verify(productoRepository, times(2)).save(any(Producto.class));
    }

    @Test
    @DisplayName("Defecto corregido: comprar 3 unidades del mismo producto ya no falla")
    void variasUnidadesDelMismoProducto() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(alimento));
        ventaGuardadaConId();

        Venta venta = ventaService.realizarVenta(1L, List.of(1L, 1L, 1L));

        assertThat(venta.getProductos()).hasSize(3);
        assertThat(venta.getTotal()).isEqualByComparingTo("47970");
        assertThat(alimento.getStock()).isEqualTo(7);
    }

    @Test
    @DisplayName("Acumula puntos de recompensa (1 por cada $1.000) asociados al cliente")
    void acumulaPuntos() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(alimento, collar));
        ventaGuardadaConId();

        Venta venta = ventaService.realizarVenta(1L, List.of(1L, 2L));

        ArgumentCaptor<Recompensa> captor = ArgumentCaptor.forClass(Recompensa.class);
        verify(recompensaRepository).save(captor.capture());
        assertThat(venta.getPuntosGanados()).isEqualTo(20);
        assertThat(captor.getValue().getPuntos()).isEqualTo(20);
        assertThat(captor.getValue().getUsuario()).isEqualTo(cliente);
        assertThat(captor.getValue().getDescripcion()).contains("#50");
    }

    @Test
    @DisplayName("Compras menores a $1.000 no generan recompensa")
    void sinPuntos() {
        Producto barato = DatosPrueba.producto(3L, "Snack", "500", 5);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(barato));
        ventaGuardadaConId();

        Venta venta = ventaService.realizarVenta(1L, List.of(3L));

        assertThat(venta.getPuntosGanados()).isZero();
        verifyNoInteractions(recompensaRepository);
    }

    @Test
    @DisplayName("Defecto corregido: si un producto no tiene stock, NO se descuenta stock de ningún otro (atomicidad)")
    void sinStockNoModificaNada() {
        collar.setStock(0);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(alimento, collar));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L, 2L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Collar antipulgas");

        assertThat(alimento.getStock()).isEqualTo(10);
        verify(productoRepository, never()).save(any());
        verifyNoInteractions(ventaRepository, recompensaRepository);
    }

    @Test
    @DisplayName("Error: se piden más unidades que el stock disponible")
    void cantidadMayorAlStock() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(collar));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(2L, 2L)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(collar.getStock()).isEqualTo(1);
    }

    @Test
    @DisplayName("Error: producto inexistente")
    void productoInexistente() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(alimento));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L, 999L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: usuario inexistente o lista de productos vacía/nula")
    void erroresDeEntrada() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ventaService.realizarVenta(9L, List.of(1L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ventaService.realizarVenta(1L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Consultas de ventas por id, por usuario y todas")
    void consultas() {
        Venta v = Venta.builder().id(1L).usuario(cliente).build();
        when(ventaRepository.findById(1L)).thenReturn(Optional.of(v));
        when(ventaRepository.findByUsuarioId(1L)).thenReturn(List.of(v));
        when(ventaRepository.findAll()).thenReturn(List.of(v));

        assertThat(ventaService.obtenerVentaPorId(1L)).contains(v);
        assertThat(ventaService.listarVentasPorUsuario(1L)).containsExactly(v);
        assertThat(ventaService.listarTodasLasVentas()).containsExactly(v);
    }
}
