package com.petsalud.fidelizacion.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "recompensas", uniqueConstraints = @UniqueConstraint(name = "uk_referencia", columnNames = "referencia"))
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
@Schema(description = "Movimiento de puntos del programa de fidelización")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Recompensa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "12", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Cliente dueño de los puntos", example = "5")
    private Long usuarioId;

    @Schema(description = "Cantidad de puntos (siempre positiva; el tipo indica si suma o resta)", example = "100")
    private Integer puntos;

    @Enumerated(EnumType.STRING)
    @Schema(example = "ACUMULACION", accessMode = Schema.AccessMode.READ_ONLY)
    private TipoMovimiento tipo;

    @Enumerated(EnumType.STRING)
    @Schema(example = "COMPRA", accessMode = Schema.AccessMode.READ_ONLY)
    private OrigenPuntos origen;

    @Schema(example = "Puntos por compra #12")
    private String descripcion;

    @Schema(description = "Referencia única del hecho que generó los puntos (evita duplicarlos si se reintenta)",
            example = "venta-12", accessMode = Schema.AccessMode.READ_ONLY)
    private String referencia;

    @Schema(type = "string", example = "2026-12-20T12:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;
}
