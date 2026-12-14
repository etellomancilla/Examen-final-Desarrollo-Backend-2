package com.petsalud.comercial.dto.reportes;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(collectionRelation = "meses")
@Schema(description = "Tendencia de compras: cantidad de ventas y monto por mes")
public record VentasPorMes(@Schema(example = "2026") Integer anio, @Schema(example = "12") Integer mes,
                           @Schema(example = "18") Long ventas, @Schema(example = "512340") BigDecimal monto) {
}
