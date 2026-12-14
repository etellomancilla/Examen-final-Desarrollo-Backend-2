package com.petsalud.clinica.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Bloques libres de 30 minutos de un veterinario en un día")
public record Disponibilidad(
        @Schema(example = "2") Long veterinarioId,
        @Schema(example = "2026-12-21") LocalDate fecha,
        @Schema(example = "[\"09:00\", \"09:30\", \"11:00\"]") List<String> bloquesLibres) {
}
