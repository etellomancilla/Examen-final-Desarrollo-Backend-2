package com.petsalud.fidelizacion.dto;

import com.petsalud.fidelizacion.entity.TipoNotificacion;

/** Notificación que envía otro microservicio (por ejemplo, los recordatorios automáticos de ms-clinica). */
public record NotificacionInternaRequest(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje) {
}
