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
@Relation(itemRelation = "cita", collectionRelation = "citas")
@Schema(description = "Cita veterinaria agendada para una mascota con un veterinario")
@Table(name = "citas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    @Schema(description = "Identificador de la cita", example = "15", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(type = "string", description = "Fecha y hora de la atención (ISO 8601)", example = "2026-12-20T10:30:00")
    private LocalDateTime fechaHora;

    @Schema(description = "Estado actual de la cita", example = "AGENDADA", accessMode = Schema.AccessMode.READ_ONLY)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private EstadoCita estado = EstadoCita.AGENDADA;

    @Schema(description = "Motivo de la consulta", example = "Control anual y vacuna antirrábica")
    private String motivo;

    // Relaciones
    @Schema(description = "Mascota atendida", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @Schema(description = "Veterinario a cargo", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;

    /**
     * Cambia el estado aplicando las reglas de negocio:
     * AGENDADA -> COMPLETADA | CANCELADA. Los estados finales no se modifican.
     */
    public void cambiarEstado(EstadoCita nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("El nuevo estado es obligatorio");
        }
        if (!estado.puedeCambiarA(nuevoEstado)) {
            throw new IllegalStateException(
                    "No se puede cambiar una cita de " + estado + " a " + nuevoEstado);
        }
        this.estado = nuevoEstado;
    }

    public void cancelar() {
        cambiarEstado(EstadoCita.CANCELADA);
    }

    public void completar() {
        cambiarEstado(EstadoCita.COMPLETADA);
    }

    public boolean estaActiva() {
        return estado == EstadoCita.AGENDADA;
    }
}
