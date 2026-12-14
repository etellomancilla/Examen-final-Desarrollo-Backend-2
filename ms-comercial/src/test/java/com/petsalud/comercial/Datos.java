package com.petsalud.comercial;

import com.petsalud.comercial.entity.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Datos de prueba compartidos; reloj fijo el 14-12-2026 a las 12:00. */
public final class Datos {

    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 12, 0);

    private Datos() {
    }

    public static Clock reloj() {
        return Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    }

    public static Proveedor proveedor() {
        return Proveedor.builder().id(1L).nombre("VetFarma").build();
    }

    public static Producto alimento() {
        return Producto.builder().id(1L).nombre("Alimento Premium 3 kg").categoria(CategoriaProducto.ALIMENTOS)
                .precio(BigDecimal.valueOf(15990)).proveedor(proveedor()).build();
    }

    public static Producto pipeta() {
        return Producto.builder().id(3L).nombre("Pipeta 10-20 kg").categoria(CategoriaProducto.MEDICAMENTOS)
                .precio(BigDecimal.valueOf(12990)).proveedor(proveedor()).build();
    }

    public static Sucursal centro() {
        return Sucursal.builder().id(1L).nombre("PetSalud Santiago Centro").region("Metropolitana").build();
    }

    public static Inventario inventario(Long id, Producto p, int stock) {
        return Inventario.builder().id(id).producto(p).sucursal(centro()).stock(stock).umbralMinimo(8).cantidadReposicion(25).build();
    }

    public static PedidoProveedor pedido(Long id, EstadoPedido estado) {
        return PedidoProveedor.builder().id(id).producto(alimento()).sucursal(centro()).proveedor(proveedor()).cantidad(25)
                .estado(estado).automatico(true).fechaCreacion(AHORA).build();
    }

    public static Venta venta(Long id, Long clienteId) {
        Venta v = Venta.builder().id(id).clienteId(clienteId).registradaPor(clienteId).sucursal(centro()).fecha(AHORA).build();
        v.getDetalles().add(VentaDetalle.builder().producto(alimento()).cantidad(2).precioUnitario(BigDecimal.valueOf(15990)).build());
        v.setTotal(v.calcularTotal());
        v.setPuntosGanados(Venta.calcularPuntos(v.getTotal()));
        return v;
    }
}
