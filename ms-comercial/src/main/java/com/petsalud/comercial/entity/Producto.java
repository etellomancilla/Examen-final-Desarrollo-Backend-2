package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
@Relation(itemRelation = "producto", collectionRelation = "productos")
@Schema(description = "Producto del catálogo. El stock se lleva por sucursal en el inventario")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(example = "Alimento Premium Adulto 3 kg")
    private String nombre;

    @Schema(example = "Alimento seco para perros adultos")
    private String descripcion;

    @Schema(example = "NutriPet")
    private String marca;

    @Enumerated(EnumType.STRING)
    @Schema(example = "ALIMENTOS")
    private CategoriaProducto categoria;

    @Schema(description = "Precio unitario en pesos", example = "15990")
    private BigDecimal precio;

    @ManyToOne
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Proveedor proveedor;

    /** Los productos no se borran (se conservan en el historial de ventas): se desactivan. */
    @Builder.Default
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private boolean activo = true;
}
