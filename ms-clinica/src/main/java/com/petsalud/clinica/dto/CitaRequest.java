package com.petsalud.clinica.dto;

import com.petsalud.clinica.entity.TipoServicio;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Datos para agendar una cita")
public record CitaRequest(
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long mascotaId,
        @Schema(example = "2", requiredMode = Schema.RequiredMode.REQUIRED) Long veterinarioId,
        @Schema(description = "Sucursal donde se atiende", example = "1") Long sucursalId,
        @Schema(type = "string", description = "Inicio, dentro del horario de atención (lunes a sábado, 09:00 a 18:00)",
                example = "2026-12-21T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED) LocalDateTime fechaHora,
        @Schema(example = "CONSULTA_GENERAL", requiredMode = Schema.RequiredMode.REQUIRED) TipoServicio tipoServicio,
        @Schema(example = "Control anual y vacuna antirrábica", requiredMode = Schema.RequiredMode.REQUIRED) String motivo) {
}
