package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import io.swagger.v3.oas.annotations.media.Schema;

/** Datos para agregar un registro al expediente médico de una mascota. */
@Schema(description = "Datos para agregar un registro al expediente médico")
public record ExpedienteRequest(
        @Schema(description = "Identificador de la mascota", example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long mascotaId,
        @Schema(description = "Identificador del veterinario que firma el registro", example = "3", requiredMode = Schema.RequiredMode.REQUIRED) Long veterinarioId,
        @Schema(description = "Descripción de la consulta", example = "Consulta por vómitos y decaimiento", requiredMode = Schema.RequiredMode.REQUIRED) String descripcion,
        @Schema(description = "Diagnóstico", example = "Gastroenteritis aguda", requiredMode = Schema.RequiredMode.REQUIRED) String diagnostico,
        @Schema(description = "Tratamiento indicado", example = "Dieta blanda por 3 días y metoclopramida", requiredMode = Schema.RequiredMode.REQUIRED) String tratamiento) {

    public void validar() {
        if (mascotaId == null || veterinarioId == null) {
            throw new IllegalArgumentException("mascotaId y veterinarioId son obligatorios");
        }
    }

    public ExpedienteMedico aEntidad() {
        return ExpedienteMedico.builder()
                .descripcion(descripcion)
                .diagnostico(diagnostico)
                .tratamiento(tratamiento)
                .build();
    }
}
