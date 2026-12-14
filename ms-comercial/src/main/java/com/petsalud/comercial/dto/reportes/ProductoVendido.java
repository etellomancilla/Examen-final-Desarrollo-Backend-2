package com.petsalud.comercial.dto.reportes;

import com.petsalud.comercial.entity.CategoriaProducto;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(collectionRelation = "productos")
@Schema(description = "Unidades vendidas y monto por producto")
public record ProductoVendido(@Schema(example = "1") Long productoId, @Schema(example = "Alimento Premium Adulto 3 kg") String nombre,
                              @Schema(example = "ALIMENTOS") CategoriaProducto categoria, @Schema(example = "42") Long unidades,
                              @Schema(example = "671580") BigDecimal monto) {
}
