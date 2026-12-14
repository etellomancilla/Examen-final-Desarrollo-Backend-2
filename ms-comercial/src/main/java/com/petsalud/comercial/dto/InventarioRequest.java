package com.petsalud.comercial.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Alta de un producto en el inventario de una sucursal")
public record InventarioRequest(
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long productoId,
        @Schema(example = "2", requiredMode = Schema.RequiredMode.REQUIRED) Long sucursalId,
        @Schema(example = "20") int stock,
        @Schema(example = "5") int umbralMinimo,
        @Schema(example = "20") int cantidadReposicion) {
}
