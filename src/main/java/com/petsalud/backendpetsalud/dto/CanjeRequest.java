package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Datos para canjear puntos del programa de recompensas. */
@Schema(description = "Datos para canjear puntos")
public record CanjeRequest(
        @Schema(description = "Puntos a canjear (deben ser mayores a 0 y no superar el saldo)", example = "100", requiredMode = Schema.RequiredMode.REQUIRED) Integer puntos,
        @Schema(description = "Detalle del canje", example = "Descuento de $5.000 en la próxima consulta") String descripcion) {
}
