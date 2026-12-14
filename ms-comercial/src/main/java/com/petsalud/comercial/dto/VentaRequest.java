package com.petsalud.comercial.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Venta de productos. Si compra un CLIENTE, el cliente es siempre el usuario autenticado")
public record VentaRequest(
        @Schema(description = "Cliente; obligatorio cuando registra la venta recepción o administración", example = "5") Long clienteId,
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long sucursalId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Item> items) {

    @Schema(description = "Producto y cantidad")
    public record Item(@Schema(example = "1") Long productoId, @Schema(example = "2") int cantidad) {
    }
}
