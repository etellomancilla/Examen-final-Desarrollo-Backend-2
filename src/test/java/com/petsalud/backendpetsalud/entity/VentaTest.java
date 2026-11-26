package com.petsalud.backendpetsalud.entity;

import com.petsalud.backendpetsalud.DatosPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Entidad Venta y control de stock de Producto")
class VentaTest {

    @Nested
    @DisplayName("Transacción y vínculo con productos")
    class Transaccion {

        @Test
        @DisplayName("El total es la suma de los precios de todos los productos")
        void totalEsSumaDePrecios() {
            Venta venta = Venta.builder()
                    .usuario(DatosPrueba.cliente())
                    .productos(List.of(
                            DatosPrueba.producto(1L, "Alimento", "15990", 10),
                            DatosPrueba.producto(2L, "Collar", "4990", 5)))
                    .build();

            assertThat(venta.calcularTotal()).isEqualByComparingTo("20980");
            assertThat(venta.getUsuario().tieneRol(Rol.CLIENTE)).isTrue();
        }

        @Test
        @DisplayName("Un producto repetido cuenta como varias unidades")
        void productoRepetido() {
            Producto p = DatosPrueba.producto(1L, "Antiparasitario", "8000", 10);
            Venta venta = Venta.builder().productos(List.of(p, p, p)).build();
            assertThat(venta.calcularTotal()).isEqualByComparingTo("24000");
        }

        @Test
        @DisplayName("Venta sin productos, con lista nula o precio nulo no falla y suma lo válido")
        void casosBorde() {
            assertThat(Venta.builder().build().calcularTotal()).isEqualByComparingTo(BigDecimal.ZERO);
            Venta nula = new Venta();
            nula.setProductos(null);
            assertThat(nula.calcularTotal()).isEqualByComparingTo(BigDecimal.ZERO);

            Producto sinPrecio = Producto.builder().nombre("X").stock(1).build();
            List<Producto> lista = new ArrayList<>(List.of(sinPrecio, DatosPrueba.producto(2L, "Y", "1000", 1)));
            assertThat(Venta.builder().productos(lista).build().calcularTotal()).isEqualByComparingTo("1000");
        }

        @ParameterizedTest(name = "total {0} -> {1} puntos")
        @CsvSource({"20980,20", "999,0", "1000,1", "0,0", "-500,0"})
        @DisplayName("Programa de recompensas: 1 punto por cada $1.000")
        void calculoDePuntos(String total, int puntos) {
            assertThat(Venta.calcularPuntos(new BigDecimal(total))).isEqualTo(puntos);
        }

        @Test
        @DisplayName("Total nulo entrega 0 puntos")
        void puntosConTotalNulo() {
            assertThat(Venta.calcularPuntos(null)).isZero();
        }
    }

    @Nested
    @DisplayName("Control de stock")
    class ControlDeStock {

        @Test
        @DisplayName("Descontar stock reduce las unidades disponibles")
        void descontarStock() {
            Producto p = DatosPrueba.producto(1L, "Shampoo", "5990", 5);
            p.descontarStock(2);
            assertThat(p.getStock()).isEqualTo(3);
        }

        @Test
        @DisplayName("Se puede vender exactamente todo el stock")
        void venderTodoElStock() {
            Producto p = DatosPrueba.producto(1L, "Shampoo", "5990", 2);
            p.descontarStock(2);
            assertThat(p.getStock()).isZero();
            assertThat(p.tieneStock(1)).isFalse();
        }

        @Test
        @DisplayName("Error: no se permite stock negativo")
        void stockInsuficiente() {
            Producto p = DatosPrueba.producto(1L, "Shampoo", "5990", 1);
            assertThatThrownBy(() -> p.descontarStock(2))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Stock insuficiente");
            assertThat(p.getStock()).isEqualTo(1);
        }

        @Test
        @DisplayName("Error: cantidad a descontar debe ser positiva; stock nulo equivale a sin stock")
        void cantidadInvalida() {
            Producto p = DatosPrueba.producto(1L, "Shampoo", "5990", 5);
            assertThatThrownBy(() -> p.descontarStock(0)).isInstanceOf(IllegalArgumentException.class);
            Producto sinStock = Producto.builder().nombre("Z").build();
            assertThat(sinStock.tieneStock(1)).isFalse();
            assertThatThrownBy(() -> sinStock.descontarStock(1)).hasMessageContaining("disponible: 0");
        }

        @Test
        @DisplayName("Alerta de reabastecimiento cuando el stock está bajo el umbral")
        void alertaReabastecimiento() {
            assertThat(DatosPrueba.producto(1L, "A", "1", 3).requiereReabastecimiento(5)).isTrue();
            assertThat(DatosPrueba.producto(2L, "B", "1", 10).requiereReabastecimiento(5)).isFalse();
            assertThat(Producto.builder().build().requiereReabastecimiento(5)).isTrue();
        }
    }
}
