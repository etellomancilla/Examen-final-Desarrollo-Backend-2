package com.petsalud.fidelizacion.entity;

/** Tipos de notificación que pide el caso: promociones, adopción, eventos y recordatorios de salud. */
public enum TipoNotificacion {
    PROMOCION, CAMPANIA_ADOPCION, EVENTO, RECORDATORIO_CITA, RECORDATORIO_SALUD, SISTEMA;

    /** Las comunicaciones comerciales respetan el derecho de oposición del cliente. */
    public boolean esComercial() {
        return this == PROMOCION || this == CAMPANIA_ADOPCION || this == EVENTO;
    }
}
