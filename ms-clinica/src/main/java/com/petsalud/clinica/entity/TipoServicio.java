package com.petsalud.clinica.entity;

/**
 * Servicios que ofrece la clínica, con su duración (para la agenda) y los puntos de fidelización que entregan.
 */
public enum TipoServicio {
    CONSULTA_GENERAL("Consulta general", 30, 50),
    VACUNACION("Vacunación", 30, 30),
    DESPARASITACION("Desparasitación", 30, 20),
    CONTROL("Control", 30, 30),
    ESTERILIZACION("Esterilización", 90, 120),
    CIRUGIA("Cirugía", 120, 150),
    PELUQUERIA("Peluquería", 60, 40),
    BANIO("Baño", 60, 30);

    private final String nombre;
    private final int duracionMinutos;
    private final int puntos;

    TipoServicio(String nombre, int duracionMinutos, int puntos) {
        this.nombre = nombre;
        this.duracionMinutos = duracionMinutos;
        this.puntos = puntos;
    }

    /** Nombre para mostrar en notificaciones. */
    public String getNombre() {
        return nombre;
    }

    public int getDuracionMinutos() {
        return duracionMinutos;
    }

    public int getPuntos() {
        return puntos;
    }
}
