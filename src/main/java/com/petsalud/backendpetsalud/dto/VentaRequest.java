package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** Datos para registrar una venta. */
@Schema(description = "Datos para registrar una venta")
public record VentaRequest(
        @Schema(description = "Identificador del cliente que compra", example = "2", requiredMode = Schema.RequiredMode.REQUIRED) Long usuarioId,
        @ArraySchema(arraySchema = @Schema(description = "Identificadores de los productos; repetir un id equivale a comprar varias unidades", example = "[1, 1, 4]"),
                schema = @Schema(type = "integer", format = "int64"))
        List<Long> productosIds) {

    public void validar() {
        if (usuarioId == null) {
            throw new IllegalArgumentException("usuarioId es obligatorio");
        }
    }
}
