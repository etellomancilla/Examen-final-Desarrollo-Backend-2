package com.petsalud.clinica.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de una ejecución del proceso de recordatorios")
public record ResumenRecordatorios(
        @Schema(description = "Recordatorios de citas en las próximas 24 horas", example = "2") int citasRecordadas,
        @Schema(description = "Recordatorios de vacunas, desparasitaciones y controles de los próximos 7 días", example = "1") int controlesRecordados,
        @Schema(description = "Citas completadas cuyos puntos se acreditaron en este reintento", example = "0") int puntosReintentados) {
}
