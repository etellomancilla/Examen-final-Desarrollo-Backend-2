package com.petsalud.comercial.dto.reportes;

import com.petsalud.comercial.entity.CategoriaProducto;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(collectionRelation = "categorias")
@Schema(description = "Unidades vendidas y monto por categoría")
public record VentasPorCategoria(@Schema(example = "MEDICAMENTOS") CategoriaProducto categoria, @Schema(example = "25") Long unidades,
                                 @Schema(example = "189750") BigDecimal monto) {
}
