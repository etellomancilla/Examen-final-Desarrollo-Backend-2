package com.petsalud.comercial.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Configuración de la reposición automática")
public record UmbralRequest(
        @Schema(description = "Bajo este stock se genera la orden de compra", example = "8") int umbralMinimo,
        @Schema(description = "Unidades a pedir", example = "25") int cantidadReposicion) {
}
