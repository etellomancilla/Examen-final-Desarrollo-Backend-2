package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "ventas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    private BigDecimal total;

    private Integer puntosGanados;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    /** Cada elemento representa una unidad vendida (un producto puede repetirse). */
    @ManyToMany
    @JoinTable(
            name = "venta_productos",
            joinColumns = @JoinColumn(name = "venta_id"),
            inverseJoinColumns = @JoinColumn(name = "producto_id")
    )
    @Builder.Default
    private List<Producto> productos = new ArrayList<>();

    /** Suma de los precios de todas las unidades de la venta. */
    public BigDecimal calcularTotal() {
        if (productos == null) {
            return BigDecimal.ZERO;
        }
        return productos.stream()
                .map(Producto::getPrecio)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Programa de recompensas: 1 punto por cada $1.000 del total. */
    public static int calcularPuntos(BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return 0;
        }
        return total.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue();
    }
}
