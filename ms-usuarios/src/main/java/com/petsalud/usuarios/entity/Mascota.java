package com.petsalud.usuarios.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;
import java.time.Period;

@Entity
@Table(name = "mascotas")
@Relation(itemRelation = "mascota", collectionRelation = "mascotas")
@Schema(description = "Perfil de una mascota")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre", example = "Firulais")
    private String nombre;

    @Schema(description = "Especie", example = "Perro")
    private String especie;

    @Schema(description = "Raza", example = "Quiltro")
    private String raza;

    @Schema(description = "Fecha de nacimiento", example = "2022-05-10")
    private LocalDate fechaNacimiento;

    @Schema(description = "Sexo (M/H)", example = "M")
    private String sexo;

    @ManyToOne
    @JoinColumn(name = "propietario_id")
    @Schema(description = "Dueño de la mascota", accessMode = Schema.AccessMode.READ_ONLY)
    @ToString.Exclude
    private Usuario propietario;

    @Schema(description = "Edad en años cumplidos", example = "3", accessMode = Schema.AccessMode.READ_ONLY)
    public Integer getEdad() {
        return fechaNacimiento == null ? null : Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    public Long getPropietarioId() {
        return propietario == null ? null : propietario.getId();
    }
}
