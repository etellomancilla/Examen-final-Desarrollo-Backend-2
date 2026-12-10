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
@Relation(itemRelation = "notificacion", collectionRelation = "notificaciones")
@Schema(description = "Notificación enviada a un usuario")
@Table(name = "notificaciones")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notificacion {

    @Schema(description = "Identificador de la notificación", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Texto de la notificación", example = "Recuerda la cita de Firulais mañana a las 10:30")
    private String mensaje;

    @Schema(description = "Tipo: Promoción, Recordatorio o Evento", example = "Recordatorio")
    private String tipo; // Ejemplos: "Promoción", "Recordatorio", "Evento"

    @Schema(type = "string", description = "Fecha de envío", example = "2026-12-19T09:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Schema(description = "Indica si el usuario ya la leyó", example = "false", accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean leida;

    // Relaciones
    @Schema(description = "Destinatario", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
}
