package com.petsalud.comercial.dto;

import com.petsalud.comercial.entity.CategoriaProducto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Datos de un producto del catálogo")
public record ProductoRequest(
        @Schema(example = "Antiparasitario externo 10-20 kg", requiredMode = Schema.RequiredMode.REQUIRED) String nombre,
        @Schema(example = "Pipeta mensual para perros medianos") String descripcion,
        @Schema(example = "VetPro") String marca,
        @Schema(example = "MEDICAMENTOS", requiredMode = Schema.RequiredMode.REQUIRED) CategoriaProducto categoria,
        @Schema(example = "12990", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal precio,
        @Schema(description = "Proveedor que lo abastece", example = "1") Long proveedorId) {
}
