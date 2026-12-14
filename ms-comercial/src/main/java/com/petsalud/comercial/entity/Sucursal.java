package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

@Entity
@Table(name = "sucursales")
@Relation(itemRelation = "sucursal", collectionRelation = "sucursales")
@Schema(description = "Sucursal de la clínica (Región Metropolitana y Valparaíso)")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Sucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(example = "PetSalud Providencia")
    private String nombre;

    @Schema(example = "Metropolitana")
    private String region;

    @Schema(example = "Providencia")
    private String comuna;

    @Schema(example = "Av. Providencia 1234")
    private String direccion;

    @Schema(example = "+56 2 2987 6543")
    private String telefono;
}
