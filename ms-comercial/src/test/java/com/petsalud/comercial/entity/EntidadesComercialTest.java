package com.petsalud.comercial.entity;

import com.petsalud.comercial.Datos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Reglas de negocio de inventario, pedidos y ventas")
class EntidadesComercialTest {

    @Test
    @DisplayName("El stock nunca queda negativo; reponer suma; bajo el umbral se marca la alerta")
    void inventario() {
        Inventario i = Datos.inventario(1L, Datos.alimento(), 10);
        assertThat(i.isBajoUmbral()).isFalse();
        i.descontar(3);
        assertThat(i.getStock()).isEqualTo(7);
        assertThat(i.isBajoUmbral()).isTrue();
        assertThatThrownBy(() -> i.descontar(8)).isInstanceOf(IllegalStateException.class).hasMessageContaining("disponible: 7");
        assertThatThrownBy(() -> i.descontar(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> i.reponer(-1)).isInstanceOf(IllegalArgumentException.class);
        i.reponer(25);
        assertThat(i.getStock()).isEqualTo(32);
        assertThat(i.tieneStock(0)).isFalse();
    }

    @Test
    @DisplayName("Un pedido solo se recibe o cancela si está PENDIENTE")
    void pedido() {
        PedidoProveedor p = Datos.pedido(1L, EstadoPedido.PENDIENTE);
        p.marcarRecibido(Datos.AHORA);
        assertThat(p.getEstado()).isEqualTo(EstadoPedido.RECIBIDO);
        assertThat(p.getFechaRecepcion()).isEqualTo(Datos.AHORA);
        assertThatThrownBy(p::cancelar).isInstanceOf(IllegalStateException.class).hasMessageContaining("RECIBIDO");
        PedidoProveedor otro = Datos.pedido(2L, EstadoPedido.PENDIENTE);
        otro.cancelar();
        assertThatThrownBy(() -> otro.marcarRecibido(Datos.AHORA)).isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest(name = "${0} -> {1} puntos")
    @CsvSource({"0,0", "999,0", "1000,1", "46950,46", "-5,0"})
    @DisplayName("1 punto por cada $1.000")
    void puntos(int total, int esperados) {
        assertThat(Venta.calcularPuntos(BigDecimal.valueOf(total))).isEqualTo(esperados);
    }

    @Test
    @DisplayName("El total suma cantidad por precio de cada línea; sin total no hay puntos")
    void total() {
        Venta v = Datos.venta(1L, 5L);
        v.getDetalles().add(VentaDetalle.builder().producto(Datos.pipeta()).cantidad(1).precioUnitario(BigDecimal.valueOf(12990)).build());
        assertThat(v.calcularTotal()).isEqualByComparingTo("44970");
        assertThat(Venta.calcularPuntos(null)).isZero();
    }
}
