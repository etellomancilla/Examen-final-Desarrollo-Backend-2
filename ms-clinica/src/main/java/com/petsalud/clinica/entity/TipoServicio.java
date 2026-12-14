package com.petsalud.clinica.entity;

/**
 * Servicios que ofrece la clínica, con su duración (para la agenda) y los puntos de fidelización que entregan.
 */
public enum TipoServicio {
    CONSULTA_GENERAL(30, 50),
    VACUNACION(30, 30),
    DESPARASITACION(30, 20),
    CONTROL(30, 30),
    ESTERILIZACION(90, 120),
    CIRUGIA(120, 150),
    PELUQUERIA(60, 40),
    BANIO(60, 30);

    private final int duracionMinutos;
    private final int puntos;

    TipoServicio(int duracionMinutos, int puntos) {
        this.duracionMinutos = duracionMinutos;
        this.puntos = puntos;
    }

    public int getDuracionMinutos() {
        return duracionMinutos;
    }

    public int getPuntos() {
        return puntos;
    }
}
