package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

@Entity
@Table(name = "proveedores")
@Relation(itemRelation = "proveedor", collectionRelation = "proveedores")
@Schema(description = "Proveedor al que se envían las órdenes de compra")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(example = "Distribuidora VetSur SpA")
    private String nombre;

    @Schema(example = "76.123.456-7")
    private String rut;

    @Schema(example = "pedidos@vetsur.cl")
    private String email;

    @Schema(example = "+56 2 2345 6789")
    private String telefono;
}
