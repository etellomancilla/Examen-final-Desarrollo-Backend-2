package com.petsalud.comercial;

import com.petsalud.comercial.cliente.FidelizacionCliente;
import com.petsalud.comercial.cliente.UsuariosCliente;
import com.petsalud.comercial.dto.VentaRequest;
import com.petsalud.comercial.dto.VentaRequest.Item;
import com.petsalud.comercial.entity.*;
import com.petsalud.comercial.repository.*;
import com.petsalud.comercial.service.VentaService;
import com.petsalud.common.pruebas.ComoUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Prueba de integración con la base H2 real: la venta es atómica, genera la orden de compra automática
 * y el control optimista impide que dos operaciones simultáneas pisen el mismo stock.
 */
@SpringBootTest
@DisplayName("Integridad de compras: transacción, reposición automática y concurrencia")
class IntegridadVentasTest {

    @Autowired private VentaService ventaService;
    @Autowired private SucursalRepository sucursales;
    @Autowired private ProductoRepository productos;
    @Autowired private InventarioRepository inventarios;
    @Autowired private PedidoProveedorRepository pedidos;
    @Autowired private VentaRepository ventas;
    @MockBean private UsuariosCliente usuarios;
    @MockBean private FidelizacionCliente fidelizacion;

    private Sucursal sucursal;
    private Inventario alimento;
    private Inventario pipeta;

    @BeforeEach
    void datos() {
        ventas.deleteAll();
        pedidos.deleteAll();
        inventarios.deleteAll();
        productos.deleteAll();
        sucursales.deleteAll();
        sucursal = sucursales.save(Sucursal.builder().nombre("Centro").build());
        Producto a = productos.save(Producto.builder().nombre("Alimento").categoria(CategoriaProducto.ALIMENTOS).precio(BigDecimal.valueOf(15990)).build());
        Producto p = productos.save(Producto.builder().nombre("Pipeta").categoria(CategoriaProducto.MEDICAMENTOS).precio(BigDecimal.valueOf(12990)).build());
        alimento = inventarios.save(Inventario.builder().producto(a).sucursal(sucursal).stock(10).umbralMinimo(8).cantidadReposicion(25).build());
        pipeta = inventarios.save(Inventario.builder().producto(p).sucursal(sucursal).stock(2).umbralMinimo(1).cantidadReposicion(10).build());
    }

    @Test
    @ComoUsuario(id = 5, rol = "CLIENTE")
    @DisplayName("Una venta que deja el stock bajo el umbral genera la orden de compra automática")
    void ordenAutomatica() {
        Venta v = ventaService.registrar(new VentaRequest(null, sucursal.getId(), List.of(new Item(alimento.getProducto().getId(), 3))));

        assertThat(ventas.findById(v.getId())).isPresent();
        assertThat(inventarios.findById(alimento.getId()).orElseThrow().getStock()).isEqualTo(7);
        List<PedidoProveedor> generados = pedidos.findByEstadoOrderByFechaCreacionDesc(EstadoPedido.PENDIENTE);
        assertThat(generados).hasSize(1);
        assertThat(generados.get(0).isAutomatico()).isTrue();
        assertThat(generados.get(0).getCantidad()).isEqualTo(25);
    }

    @Test
    @ComoUsuario(id = 5, rol = "CLIENTE")
    @DisplayName("Si un producto no alcanza, la base queda intacta (rollback): ni stock descontado ni venta ni pedido")
    void rollback() {
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(null, sucursal.getId(),
                List.of(new Item(alimento.getProducto().getId(), 5), new Item(pipeta.getProducto().getId(), 3)))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(inventarios.findById(alimento.getId()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(inventarios.findById(pipeta.getId()).orElseThrow().getStock()).isEqualTo(2);
        assertThat(ventas.count()).isZero();
        assertThat(pedidos.count()).isZero();
    }

    @Test
    @DisplayName("Dos operaciones que leyeron el mismo stock: la segunda en guardar falla (control optimista, se responde 409)")
    void concurrencia() {
        Inventario primeraLectura = inventarios.findById(alimento.getId()).orElseThrow();
        Inventario segundaLectura = inventarios.findById(alimento.getId()).orElseThrow();

        primeraLectura.descontar(6);
        inventarios.save(primeraLectura);
        segundaLectura.descontar(6);

        assertThatThrownBy(() -> inventarios.save(segundaLectura)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(inventarios.findById(alimento.getId()).orElseThrow().getStock()).isEqualTo(4);
    }
}
