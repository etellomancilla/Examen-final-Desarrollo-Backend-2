package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Relation(itemRelation = "expediente", collectionRelation = "expedientes")
@Schema(description = "Registro del historial clínico de una mascota")
@Table(name = "expedientes_medicos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    @Schema(description = "Identificador del registro", example = "8", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(type = "string", description = "Fecha del registro (la asigna el servidor)", example = "2026-12-20T11:05:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Schema(description = "Descripción de la consulta", example = "Consulta por vómitos y decaimiento")
    @Column(length = 2000)
    private String descripcion;

    @Schema(description = "Diagnóstico", example = "Gastroenteritis aguda")
    private String diagnostico;

    @Schema(description = "Tratamiento indicado", example = "Dieta blanda por 3 días y metoclopramida")
    @Column(length = 2000)
    private String tratamiento;

    // Relaciones
    @Schema(description = "Mascota a la que pertenece el registro", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @Schema(description = "Veterinario que firma el registro", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;

    /** Un registro clínico está completo si tiene descripción, diagnóstico y tratamiento. */
    public boolean tieneDatosClinicosCompletos() {
        return noVacio(descripcion) && noVacio(diagnostico) && noVacio(tratamiento);
    }

    /** Completo = datos clínicos + mascota + veterinario responsable + fecha. */
    public boolean esCompleto() {
        return tieneDatosClinicosCompletos() && mascota != null && veterinario != null && fecha != null;
    }

    private static boolean noVacio(String valor) {
        return valor != null && !valor.isBlank();
    }
}
