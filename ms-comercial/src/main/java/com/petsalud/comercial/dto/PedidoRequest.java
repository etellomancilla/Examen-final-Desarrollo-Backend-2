package com.petsalud.comercial.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Orden de compra manual a proveedor")
public record PedidoRequest(
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long productoId,
        @Schema(example = "2", requiredMode = Schema.RequiredMode.REQUIRED) Long sucursalId,
        @Schema(example = "15", requiredMode = Schema.RequiredMode.REQUIRED) int cantidad) {
}
