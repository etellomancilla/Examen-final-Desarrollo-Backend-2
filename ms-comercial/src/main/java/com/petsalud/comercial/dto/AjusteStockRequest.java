package com.petsalud.comercial.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Ajuste manual de stock: positivo para ingresos, negativo para mermas o vencimientos")
public record AjusteStockRequest(
        @Schema(example = "-2", requiredMode = Schema.RequiredMode.REQUIRED) int cantidad,
        @Schema(example = "Producto vencido", requiredMode = Schema.RequiredMode.REQUIRED) String motivo) {
}
