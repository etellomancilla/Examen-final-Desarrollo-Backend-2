package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/** Datos para agendar una cita. */
@Schema(description = "Datos para agendar una cita")
public record CitaRequest(
        @Schema(description = "Identificador de la mascota", example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long mascotaId,
        @Schema(description = "Identificador del veterinario", example = "3", requiredMode = Schema.RequiredMode.REQUIRED) Long veterinarioId,
        @Schema(type = "string", description = "Fecha y hora futura de la cita (ISO 8601)", example = "2026-12-20T10:30:00", requiredMode = Schema.RequiredMode.REQUIRED) LocalDateTime fechaHora,
        @Schema(description = "Motivo de la consulta", example = "Control anual y vacuna antirrábica", requiredMode = Schema.RequiredMode.REQUIRED) String motivo) {

    public void validar() {
        if (mascotaId == null || veterinarioId == null) {
            throw new IllegalArgumentException("mascotaId y veterinarioId son obligatorios");
        }
    }
}
