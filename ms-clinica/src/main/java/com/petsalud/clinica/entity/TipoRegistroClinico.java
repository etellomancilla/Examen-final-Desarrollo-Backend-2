package com.petsalud.clinica.entity;

/** Tipos de registro del historial médico que pide el caso: vacunaciones, diagnósticos, tratamientos y laboratorio. */
public enum TipoRegistroClinico {
    CONSULTA("consulta"), CONTROL("control"), VACUNACION("vacuna"), DESPARASITACION("desparasitación"),
    LABORATORIO("examen de laboratorio"), CIRUGIA("cirugía");

    private final String nombre;

    TipoRegistroClinico(String nombre) {
        this.nombre = nombre;
    }

    /** Nombre para mostrar en notificaciones, en minúsculas. */
    public String getNombre() {
        return nombre;
    }

    /** Vacunas y desparasitaciones exigen la fecha de la próxima dosis (genera el recordatorio automático). */
    public boolean requiereProximaDosis() {
        return this == VACUNACION || this == DESPARASITACION;
    }

    public boolean requiereDiagnostico() {
        return this == CONSULTA || this == CONTROL || this == CIRUGIA;
    }
}
