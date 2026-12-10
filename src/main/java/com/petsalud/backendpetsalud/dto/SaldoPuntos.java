package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

/** Resumen del programa de recompensas de un cliente. */
@Relation(itemRelation = "saldo")
@Schema(description = "Saldo de puntos de un cliente")
public record SaldoPuntos(
        @Schema(description = "Identificador del cliente", example = "2") Long usuarioId,
        @Schema(description = "Total de puntos acumulados por compras y bonificaciones", example = "350") int puntosAcumulados,
        @Schema(description = "Total de puntos canjeados", example = "100") int puntosCanjeados,
        @Schema(description = "Puntos disponibles para canjear", example = "250") int saldo) {
}
