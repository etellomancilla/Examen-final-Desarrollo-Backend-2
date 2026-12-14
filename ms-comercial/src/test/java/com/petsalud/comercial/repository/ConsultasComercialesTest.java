package com.petsalud.comercial.repository;

import com.petsalud.comercial.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@DisplayName("Consultas JPQL de reportes y alertas sobre H2")
class ConsultasComercialesTest {

    @Autowired private SucursalRepository sucursales;
    @Autowired private ProductoRepository productos;
    @Autowired private InventarioRepository inventarios;
    @Autowired private VentaRepository ventas;
    @Autowired private PedidoProveedorRepository pedidos;

    private Sucursal centro;
    private Sucursal vina;
    private Producto alimento;
    private Producto pipeta;

    @BeforeEach
    void datos() {
        centro = sucursales.save(Sucursal.builder().nombre("Centro").build());
        vina = sucursales.save(Sucursal.builder().nombre("Viña").build());
        alimento = productos.save(Producto.builder().nombre("Alimento").categoria(CategoriaProducto.ALIMENTOS).precio(BigDecimal.valueOf(10000)).build());
        pipeta = productos.save(Producto.builder().nombre("Pipeta").categoria(CategoriaProducto.MEDICAMENTOS).precio(BigDecimal.valueOf(5000)).build());
        productos.save(Producto.builder().nombre("Viejo").categoria(CategoriaProducto.ALIMENTOS).precio(BigDecimal.ONE).activo(false).build());
        venta(centro, LocalDateTime.of(2026, 11, 3, 10, 0), alimento, 3, pipeta, 1);
        venta(vina, LocalDateTime.of(2026, 12, 1, 10, 0), alimento, 1, pipeta, 4);
        venta(centro, LocalDateTime.of(2026, 12, 9, 10, 0), alimento, 2, pipeta, 2);
    }

    private void venta(Sucursal s, LocalDateTime fecha, Producto p1, int c1, Producto p2, int c2) {
        Venta v = Venta.builder().clienteId(5L).sucursal(s).fecha(fecha).build();
        v.getDetalles().add(VentaDetalle.builder().producto(p1).cantidad(c1).precioUnitario(p1.getPrecio()).build());
        v.getDetalles().add(VentaDetalle.builder().producto(p2).cantidad(c2).precioUnitario(p2.getPrecio()).build());
        v.setTotal(v.calcularTotal());
        v.setPuntosGanados(Venta.calcularPuntos(v.getTotal()));
        ventas.save(v);
    }

    @Test
    @DisplayName("Productos más vendidos por unidades, con su monto")
    void masVendidos() {
        assertThat(ventas.productosMasVendidos(PageRequest.of(0, 10)))
                .extracting("nombre", "unidades").containsExactly(tuple("Pipeta", 7L), tuple("Alimento", 6L));
        assertThat(ventas.productosMasVendidos(PageRequest.of(0, 1)).get(0).monto()).isEqualByComparingTo("35000");
    }

    @Test
    @DisplayName("Tendencia mensual, ventas por sucursal y por categoría")
    void tendencias() {
        assertThat(ventas.ventasPorMes()).extracting("anio", "mes", "ventas").containsExactly(tuple(2026, 11, 1L), tuple(2026, 12, 2L));
        assertThat(ventas.ventasPorSucursal()).extracting("sucursal", "ventas").containsExactly(tuple("Centro", 2L), tuple("Viña", 1L));
        assertThat(ventas.ventasPorCategoria()).extracting("categoria", "unidades")
                .containsExactly(tuple(CategoriaProducto.ALIMENTOS, 6L), tuple(CategoriaProducto.MEDICAMENTOS, 7L));
        assertThat(ventas.findByPuntosAcreditadosFalseAndPuntosGanadosGreaterThan(0)).hasSize(3);
    }

    @Test
    @DisplayName("Alertas de stock bajo el umbral y verificación de pedido pendiente")
    void alertas() {
        inventarios.save(Inventario.builder().producto(alimento).sucursal(centro).stock(3).umbralMinimo(8).build());
        inventarios.save(Inventario.builder().producto(pipeta).sucursal(centro).stock(30).umbralMinimo(8).build());
        assertThat(inventarios.bajoUmbral()).extracting(i -> i.getProducto().getNombre()).containsExactly("Alimento");
        assertThat(productos.findByActivoTrueOrderByNombre()).extracting(Producto::getNombre).containsExactly("Alimento", "Pipeta");

        pedidos.save(PedidoProveedor.builder().producto(alimento).sucursal(centro).cantidad(10).fechaCreacion(LocalDateTime.now()).build());
        assertThat(pedidos.existsByProducto_IdAndSucursal_IdAndEstado(alimento.getId(), centro.getId(), EstadoPedido.PENDIENTE)).isTrue();
        assertThat(pedidos.existsByProducto_IdAndSucursal_IdAndEstado(pipeta.getId(), centro.getId(), EstadoPedido.PENDIENTE)).isFalse();
    }
}
