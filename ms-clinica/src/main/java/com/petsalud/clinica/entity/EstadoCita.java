package com.petsalud.clinica.entity;

import java.text.Normalizer;
import java.util.Locale;

/** Estados de una cita. Solo una cita AGENDADA puede cambiar; COMPLETADA y CANCELADA son finales. */
public enum EstadoCita {
    AGENDADA, COMPLETADA, CANCELADA;

    public boolean puedeCambiarA(EstadoCita nuevo) {
        return this == AGENDADA && nuevo != null && nuevo != AGENDADA;
    }

    public static EstadoCita desdeTexto(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El estado de la cita es obligatorio");
        }
        String n = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        try {
            return EstadoCita.valueOf(n);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado de cita inválido: '" + valor + "'. Valores permitidos: AGENDADA, COMPLETADA, CANCELADA");
        }
    }
}
