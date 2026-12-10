package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Tipo de movimiento del programa de recompensas. */
@Schema(description = "ACUMULACION suma puntos al saldo; CANJE los descuenta")
public enum TipoMovimientoPuntos {
    ACUMULACION,
    CANJE
}
