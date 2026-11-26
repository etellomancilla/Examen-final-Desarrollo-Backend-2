package com.petsalud.backendpetsalud.entity;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Estados posibles de una cita veterinaria.
 * Reemplaza el String libre original, que aceptaba cualquier valor (p. ej. "xyz").
 */
public enum EstadoCita {
    AGENDADA,
    COMPLETADA,
    CANCELADA;

    /** Solo una cita AGENDADA puede cambiar de estado; COMPLETADA y CANCELADA son estados finales. */
    public boolean puedeCambiarA(EstadoCita nuevo) {
        return this == AGENDADA && nuevo != null && nuevo != AGENDADA;
    }

    /** Convierte texto como "Agendada", "completada" o "CANCELADA" al enum. */
    public static EstadoCita desdeTexto(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El estado de la cita es obligatorio");
        }
        String normalizado = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        try {
            return EstadoCita.valueOf(normalizado);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Estado de cita inválido: '" + valor + "'. Valores permitidos: Agendada, Completada, Cancelada");
        }
    }
}
