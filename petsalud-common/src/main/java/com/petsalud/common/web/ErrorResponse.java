package com.petsalud.common.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** Formato único de las respuestas de error en todos los microservicios. */
@Schema(description = "Respuesta de error")
public record ErrorResponse(
        @Schema(description = "Momento del error", example = "2026-12-20T10:31:02.123") String timestamp,
        @Schema(description = "Código HTTP", example = "404") int status,
        @Schema(description = "Nombre del código HTTP", example = "Not Found") String error,
        @Schema(description = "Detalle del error", example = "Cita no encontrada") String mensaje) {
}
