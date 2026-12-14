package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "venta_detalles")
@Schema(description = "Línea de una venta: producto, cantidad y precio al momento de la compra")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @ManyToOne(optional = false)
    private Producto producto;

    @Schema(example = "2")
    private int cantidad;

    @Schema(description = "Precio al momento de la venta (no cambia si después cambia el catálogo)", example = "15990")
    private BigDecimal precioUnitario;

    @Schema(example = "31980", accessMode = Schema.AccessMode.READ_ONLY)
    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
