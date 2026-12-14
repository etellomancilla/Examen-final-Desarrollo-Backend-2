package com.petsalud.fidelizacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

@Relation(itemRelation = "saldo")
@Schema(description = "Saldo de puntos de un cliente")
public record SaldoPuntos(
        @Schema(example = "5") Long usuarioId,
        @Schema(description = "Puntos acumulados por compras, servicios y bonificaciones", example = "350") int puntosAcumulados,
        @Schema(example = "100") int puntosCanjeados,
        @Schema(description = "Puntos disponibles", example = "250") int saldo) {
}
