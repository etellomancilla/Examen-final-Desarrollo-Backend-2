package com.petsalud.clinica.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "expedientes_medicos", indexes = @Index(name = "idx_expediente_mascota", columnList = "mascotaId"))
@Relation(itemRelation = "expediente", collectionRelation = "expedientes")
@Schema(description = "Registro del historial médico digital de una mascota")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(example = "1")
    private Long mascotaId;

    @JsonIgnore
    private Long clienteId;

    @Schema(description = "Veterinario que firma el registro (el usuario autenticado)", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Long veterinarioId;

    @Schema(description = "Cita en la que se registró (opcional)", example = "1")
    private Long citaId;

    @Enumerated(EnumType.STRING)
    @Schema(example = "VACUNACION")
    private TipoRegistroClinico tipo;

    @Schema(type = "string", example = "2026-12-21T10:40:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Column(length = 2000)
    @Schema(example = "Vacuna antirrábica anual, lote AR-2291")
    private String descripcion;

    @Schema(example = "Paciente sano, apto para vacunación")
    private String diagnostico;

    @Column(length = 2000)
    @Schema(example = "Reposo 24 horas")
    private String tratamiento;

    @Column(length = 2000)
    @Schema(description = "Resultados de laboratorio (obligatorio en registros LABORATORIO)", example = "Hemograma dentro de rangos normales")
    private String resultadoLaboratorio;

    @Schema(description = "Próxima dosis o control (obligatorio en vacunas y desparasitaciones)", example = "2027-12-21")
    private LocalDate proximoControl;

    @Builder.Default
    @JsonIgnore
    private boolean recordatorioEnviado = false;

    /** Valida que el registro tenga la información clínica que exige su tipo. */
    public void validar() {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de registro es obligatorio");
        }
        if (vacio(descripcion)) {
            throw new IllegalArgumentException("La descripción es obligatoria");
        }
        if (tipo.requiereDiagnostico() && (vacio(diagnostico) || vacio(tratamiento))) {
            throw new IllegalArgumentException("Un registro de tipo " + tipo + " requiere diagnóstico y tratamiento");
        }
        if (tipo == TipoRegistroClinico.LABORATORIO && vacio(resultadoLaboratorio)) {
            throw new IllegalArgumentException("Un registro de laboratorio requiere el resultado");
        }
        if (tipo.requiereProximaDosis() && proximoControl == null) {
            throw new IllegalArgumentException("Una " + tipo.name().toLowerCase() + " requiere la fecha de la próxima dosis");
        }
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
