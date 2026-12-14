package com.petsalud.fidelizacion.dto;

import com.petsalud.fidelizacion.entity.TipoNotificacion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Notificación a enviar")
public record NotificacionRequest(
        @Schema(example = "RECORDATORIO_SALUD", requiredMode = Schema.RequiredMode.REQUIRED) TipoNotificacion tipo,
        @Schema(example = "Control anual de Firulais", requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
        @Schema(example = "Te recordamos agendar el control anual de Firulais") String mensaje) {
}
