package com.petsalud.clinica.entity;

/** Tipos de registro del historial médico que pide el caso: vacunaciones, diagnósticos, tratamientos y laboratorio. */
public enum TipoRegistroClinico {
    CONSULTA, CONTROL, VACUNACION, DESPARASITACION, LABORATORIO, CIRUGIA;

    /** Vacunas y desparasitaciones exigen la fecha de la próxima dosis (genera el recordatorio automático). */
    public boolean requiereProximaDosis() {
        return this == VACUNACION || this == DESPARASITACION;
    }

    public boolean requiereDiagnostico() {
        return this == CONSULTA || this == CONTROL || this == CIRUGIA;
    }
}
