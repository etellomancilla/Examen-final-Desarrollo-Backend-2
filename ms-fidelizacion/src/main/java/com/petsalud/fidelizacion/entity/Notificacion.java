package com.petsalud.fidelizacion.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones")
@Relation(itemRelation = "notificacion", collectionRelation = "notificaciones")
@Schema(description = "Notificación enviada a un usuario")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Destinatario", example = "5", accessMode = Schema.AccessMode.READ_ONLY)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Schema(example = "RECORDATORIO_SALUD")
    private TipoNotificacion tipo;

    @Schema(example = "Vacuna antirrábica pendiente")
    private String titulo;

    @Column(length = 1000)
    @Schema(example = "A Firulais le corresponde su refuerzo de vacuna antirrábica el 2027-01-10")
    private String mensaje;

    @Schema(type = "string", example = "2026-12-19T09:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Builder.Default
    @Schema(example = "false", accessMode = Schema.AccessMode.READ_ONLY)
    private boolean leida = false;

    @Schema(description = "Campaña que la originó, si corresponde", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Long campaniaId;
}
