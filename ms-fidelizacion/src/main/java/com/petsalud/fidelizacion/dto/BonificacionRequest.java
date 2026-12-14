package com.petsalud.fidelizacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Bonificación manual de puntos")
public record BonificacionRequest(
        @Schema(example = "200", requiredMode = Schema.RequiredMode.REQUIRED) Integer puntos,
        @Schema(example = "Bonificación por cumpleaños de la mascota") String descripcion) {
}
