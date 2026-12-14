package com.petsalud.comercial.service;

import com.petsalud.comercial.Datos;
import com.petsalud.comercial.dto.AjusteStockRequest;
import com.petsalud.comercial.dto.InventarioRequest;
import com.petsalud.comercial.dto.PedidoRequest;
import com.petsalud.comercial.dto.UmbralRequest;
import com.petsalud.comercial.entity.*;
import com.petsalud.comercial.repository.InventarioRepository;
import com.petsalud.comercial.repository.PedidoProveedorRepository;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventarioService - stock por sucursal y órdenes de compra automáticas")
class InventarioServiceTest {

    @Mock private InventarioRepository inventarios;
    @Mock private PedidoProveedorRepository pedidos;
    @Mock private CatalogoService catalogo;
    private InventarioService service;

    @BeforeEach
    void preparar() {
        service = new InventarioService(inventarios, pedidos, catalogo, Datos.reloj());
    }

    private void guardarDevuelve() {
        when(inventarios.save(any(Inventario.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("Bajo el umbral se genera una orden de compra automática al proveedor del producto")
    void ordenAutomatica() {
        when(pedidos.existsByProducto_IdAndSucursal_IdAndEstado(1L, 1L, EstadoPedido.PENDIENTE)).thenReturn(false);
        when(pedidos.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));
        Optional<PedidoProveedor> p = service.verificarReposicion(Datos.inventario(1L, Datos.alimento(), 7));
        assertThat(p).isPresent();
        assertThat(p.get().isAutomatico()).isTrue();
        assertThat(p.get().getCantidad()).isEqualTo(25);
        assertThat(p.get().getProveedor().getNombre()).isEqualTo("VetFarma");
        assertThat(p.get().getFechaCreacion()).isEqualTo(Datos.AHORA);
    }

    @Test
    @DisplayName("No duplica la orden si ya hay una pendiente; no pide si el stock está bien o la reposición es 0")
    void sinDuplicados() {
        when(pedidos.existsByProducto_IdAndSucursal_IdAndEstado(1L, 1L, EstadoPedido.PENDIENTE)).thenReturn(true);
        assertThat(service.verificarReposicion(Datos.inventario(1L, Datos.alimento(), 2))).isEmpty();
        assertThat(service.verificarReposicion(Datos.inventario(1L, Datos.alimento(), 20))).isEmpty();
        Inventario sinReposicion = Datos.inventario(1L, Datos.alimento(), 2);
        sinReposicion.setCantidadReposicion(0);
        assertThat(service.verificarReposicion(sinReposicion)).isEmpty();
        verify(pedidos, never()).save(any());
    }

    @Test
    @DisplayName("Una merma que deja el stock bajo el umbral genera la orden; el ingreso suma stock")
    void ajustes() {
        guardarDevuelve();
        when(inventarios.findById(1L)).thenReturn(Optional.of(Datos.inventario(1L, Datos.alimento(), 10)));
        when(pedidos.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.ajustar(1L, new AjusteStockRequest(-4, "Vencidos")).getStock()).isEqualTo(6);
        verify(pedidos).save(any(PedidoProveedor.class));
        when(inventarios.findById(2L)).thenReturn(Optional.of(Datos.inventario(2L, Datos.pipeta(), 10)));
        assertThat(service.ajustar(2L, new AjusteStockRequest(5, "Ingreso")).getStock()).isEqualTo(15);
    }

    @Test
    @DisplayName("Ajuste en 0, sin motivo o mayor al stock -> 400 / 409")
    void ajustesInvalidos() {
        assertThatThrownBy(() -> service.ajustar(1L, new AjusteStockRequest(0, "x"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.ajustar(1L, new AjusteStockRequest(2, " "))).hasMessageContaining("motivo");
        assertThatThrownBy(() -> service.ajustar(1L, new AjusteStockRequest(2, null))).hasMessageContaining("motivo");
        when(inventarios.findById(1L)).thenReturn(Optional.of(Datos.inventario(1L, Datos.alimento(), 3)));
        assertThatThrownBy(() -> service.ajustar(1L, new AjusteStockRequest(-5, "Merma"))).isInstanceOf(IllegalStateException.class);
        when(inventarios.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.ajustar(9L, new AjusteStockRequest(1, "x"))).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Registrar un producto en una sucursal; duplicado -> 409; negativos -> 400")
    void registrar() {
        guardarDevuelve();
        when(inventarios.findByProducto_IdAndSucursal_Id(1L, 1L)).thenReturn(Optional.empty());
        when(catalogo.producto(1L)).thenReturn(Datos.alimento());
        when(catalogo.sucursal(1L)).thenReturn(Datos.centro());
        assertThat(service.registrar(new InventarioRequest(1L, 1L, 30, 8, 25)).getStock()).isEqualTo(30);

        when(inventarios.findByProducto_IdAndSucursal_Id(3L, 1L)).thenReturn(Optional.of(Datos.inventario(1L, Datos.pipeta(), 1)));
        assertThatThrownBy(() -> service.registrar(new InventarioRequest(3L, 1L, 30, 8, 25))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.registrar(new InventarioRequest(1L, 1L, -1, 8, 25))).hasMessageContaining("negativos");
        assertThatThrownBy(() -> service.registrar(new InventarioRequest(null, 1L, 1, 8, 25))).hasMessageContaining("obligatorios");
        assertThatThrownBy(() -> service.registrar(new InventarioRequest(1L, null, 1, 8, 25))).hasMessageContaining("obligatorios");
    }

    @Test
    @DisplayName("Cambiar el umbral puede gatillar la orden; consultas por sucursal, producto y alertas")
    void umbralYConsultas() {
        guardarDevuelve();
        when(inventarios.findById(1L)).thenReturn(Optional.of(Datos.inventario(1L, Datos.alimento(), 10)));
        when(pedidos.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));
        Inventario i = service.configurarUmbral(1L, new UmbralRequest(12, 30));
        assertThat(i.getUmbralMinimo()).isEqualTo(12);
        verify(pedidos).save(any(PedidoProveedor.class));
        assertThatThrownBy(() -> service.configurarUmbral(1L, new UmbralRequest(-1, 30))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.configurarUmbral(1L, new UmbralRequest(1, -30))).isInstanceOf(IllegalArgumentException.class);

        when(inventarios.findBySucursal_IdOrderByProducto_Nombre(1L)).thenReturn(List.of(i));
        when(inventarios.findByProducto_IdOrderBySucursal_Id(1L)).thenReturn(List.of(i));
        when(inventarios.bajoUmbral()).thenReturn(List.of(i));
        assertThat(service.deSucursal(1L)).hasSize(1);
        assertThat(service.deProducto(1L)).hasSize(1);
        assertThat(service.alertas()).hasSize(1);
        verify(catalogo).sucursal(1L);
        verify(catalogo).producto(1L);
    }

    @Test
    @DisplayName("Recibir un pedido suma el stock (o crea el registro si la sucursal no tenía el producto)")
    void recibir() {
        guardarDevuelve();
        when(pedidos.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));
        Inventario existente = Datos.inventario(1L, Datos.alimento(), 5);
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, EstadoPedido.PENDIENTE)));
        when(inventarios.findByProducto_IdAndSucursal_Id(1L, 1L)).thenReturn(Optional.of(existente));
        assertThat(service.recibir(1L).getEstado()).isEqualTo(EstadoPedido.RECIBIDO);
        assertThat(existente.getStock()).isEqualTo(30);

        when(pedidos.findById(2L)).thenReturn(Optional.of(Datos.pedido(2L, EstadoPedido.PENDIENTE)));
        when(inventarios.findByProducto_IdAndSucursal_Id(1L, 1L)).thenReturn(Optional.empty());
        service.recibir(2L);
        verify(inventarios).save(argThatStock(25));
    }

    private static Inventario argThatStock(int stock) {
        return org.mockito.ArgumentMatchers.argThat(i -> i != null && i.getId() == null && i.getStock() == stock);
    }

    @Test
    @DisplayName("Pedidos: listar, crear manual, cancelar; inexistente -> 404; ya recibido -> 409")
    void pedidos() {
        when(pedidos.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of());
        when(pedidos.findByEstadoOrderByFechaCreacionDesc(EstadoPedido.PENDIENTE)).thenReturn(List.of(Datos.pedido(1L, EstadoPedido.PENDIENTE)));
        assertThat(service.pedidos(null)).isEmpty();
        assertThat(service.pedidos(EstadoPedido.PENDIENTE)).hasSize(1);

        when(catalogo.producto(1L)).thenReturn(Datos.alimento());
        when(catalogo.sucursal(1L)).thenReturn(Datos.centro());
        when(pedidos.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));
        PedidoProveedor manual = service.crearPedido(new PedidoRequest(1L, 1L, 15));
        assertThat(manual.isAutomatico()).isFalse();
        assertThat(manual.getEstado()).isEqualTo(EstadoPedido.PENDIENTE);
        assertThatThrownBy(() -> service.crearPedido(new PedidoRequest(1L, 1L, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.crearPedido(new PedidoRequest(null, 1L, 2))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.crearPedido(new PedidoRequest(1L, null, 2))).isInstanceOf(IllegalArgumentException.class);

        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, EstadoPedido.PENDIENTE)));
        assertThat(service.cancelarPedido(1L).getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        when(pedidos.findById(2L)).thenReturn(Optional.of(Datos.pedido(2L, EstadoPedido.RECIBIDO)));
        assertThatThrownBy(() -> service.cancelarPedido(2L)).isInstanceOf(IllegalStateException.class);
        when(pedidos.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.pedido(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        when(inventarios.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
