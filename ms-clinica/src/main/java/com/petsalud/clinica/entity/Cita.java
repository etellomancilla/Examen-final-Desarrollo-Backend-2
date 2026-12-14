package com.petsalud.clinica.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "citas", indexes = @Index(name = "idx_cita_veterinario_fecha", columnList = "veterinarioId,fechaHora"))
@Relation(itemRelation = "cita", collectionRelation = "citas")
@Schema(description = "Cita veterinaria de una mascota con un veterinario")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Mascota atendida (ms-usuarios)", example = "1")
    private Long mascotaId;

    @Schema(description = "Dueño de la mascota al momento de agendar", example = "5", accessMode = Schema.AccessMode.READ_ONLY)
    private Long clienteId;

    @Schema(description = "Veterinario a cargo (ms-usuarios)", example = "2")
    private Long veterinarioId;

    @Schema(description = "Sucursal (ms-comercial)", example = "1")
    private Long sucursalId;

    @Schema(type = "string", description = "Inicio de la atención (ISO 8601)", example = "2026-12-21T10:00:00")
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Schema(example = "CONSULTA_GENERAL")
    private TipoServicio tipoServicio;

    @Schema(example = "Control anual y vacuna antirrábica")
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Schema(example = "AGENDADA", accessMode = Schema.AccessMode.READ_ONLY)
    private EstadoCita estado = EstadoCita.AGENDADA;

    @Builder.Default
    @Schema(description = "Los puntos del servicio ya fueron acreditados en ms-fidelizacion", accessMode = Schema.AccessMode.READ_ONLY)
    private boolean puntosAcreditados = false;

    @Builder.Default
    @JsonIgnore
    private boolean recordatorioEnviado = false;

    /** Control de concurrencia optimista: dos cambios simultáneos sobre la misma cita no se pisan. */
    @Version
    @JsonIgnore
    private Long version;

    public int duracionMinutos() {
        return tipoServicio == null ? 30 : tipoServicio.getDuracionMinutos();
    }

    public LocalDateTime fin() {
        return fechaHora.plusMinutes(duracionMinutos());
    }

    public boolean seSuperponeCon(LocalDateTime inicio, LocalDateTime termino) {
        return fechaHora.isBefore(termino) && inicio.isBefore(fin());
    }

    public void cambiarEstado(EstadoCita nuevo) {
        if (nuevo == null) {
            throw new IllegalArgumentException("El nuevo estado es obligatorio");
        }
        if (!estado.puedeCambiarA(nuevo)) {
            throw new IllegalStateException("No se puede cambiar una cita de " + estado + " a " + nuevo);
        }
        this.estado = nuevo;
    }

    public boolean estaActiva() {
        return estado == EstadoCita.AGENDADA;
    }
}
