package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "citas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private EstadoCita estado = EstadoCita.AGENDADA;

    private String motivo;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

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
