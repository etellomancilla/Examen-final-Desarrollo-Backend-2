package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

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
@Relation(itemRelation = "venta", collectionRelation = "ventas")
@Schema(description = "Venta de productos a un cliente")
@Table(name = "ventas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    @Schema(description = "Identificador de la venta", example = "50", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(type = "string", description = "Fecha de la venta", example = "2026-12-20T12:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Schema(description = "Total de la venta en pesos", example = "20980", accessMode = Schema.AccessMode.READ_ONLY)
    private BigDecimal total;

    @Schema(description = "Puntos de recompensa obtenidos (1 por cada $1.000)", example = "20", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer puntosGanados;

    // Relaciones
    @Schema(description = "Cliente que realizó la compra", accessMode = Schema.AccessMode.READ_ONLY)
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
    @Schema(description = "Productos vendidos (una entrada por unidad)", accessMode = Schema.AccessMode.READ_ONLY)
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
