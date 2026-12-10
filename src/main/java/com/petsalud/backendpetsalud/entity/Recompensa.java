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
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
@Schema(description = "Movimiento de puntos del programa de recompensas")
@Table(name = "recompensas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Recompensa {

    @Schema(description = "Identificador del movimiento", example = "12", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Cantidad de puntos (siempre positiva; el tipo indica si suma o resta)", example = "100")
    private Integer puntos;

    @Schema(description = "Tipo de movimiento: ACUMULACION o CANJE", example = "ACUMULACION", accessMode = Schema.AccessMode.READ_ONLY)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TipoMovimientoPuntos tipo = TipoMovimientoPuntos.ACUMULACION;

    @Schema(description = "Detalle del movimiento", example = "Bonificación por cumpleaños de la mascota")
    private String descripcion;

    @Schema(type = "string", description = "Fecha del movimiento", example = "2026-12-20T12:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    // Relaciones
    @Schema(description = "Cliente dueño de los puntos", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
}
