package com.petsalud.fidelizacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos para canjear puntos")
public record CanjeRequest(
        @Schema(description = "Puntos a canjear (mayor a 0 y no más que el saldo)", example = "100", requiredMode = Schema.RequiredMode.REQUIRED) Integer puntos,
        @Schema(example = "Descuento de $5.000 en la próxima consulta") String descripcion) {
}
