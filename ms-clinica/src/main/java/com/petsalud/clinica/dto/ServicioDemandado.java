package com.petsalud.clinica.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

@Relation(collectionRelation = "servicios")
@Schema(description = "Cantidad de citas por tipo de servicio")
public record ServicioDemandado(@Schema(example = "CONSULTA_GENERAL") String servicio, @Schema(example = "12") long citas) {
}
