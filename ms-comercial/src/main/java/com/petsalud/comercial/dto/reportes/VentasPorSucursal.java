package com.petsalud.comercial.dto.reportes;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(collectionRelation = "sucursales")
@Schema(description = "Cantidad de ventas y monto por sucursal")
public record VentasPorSucursal(@Schema(example = "2") Long sucursalId, @Schema(example = "PetSalud Providencia") String sucursal,
                                @Schema(example = "9") Long ventas, @Schema(example = "245900") BigDecimal monto) {
}
