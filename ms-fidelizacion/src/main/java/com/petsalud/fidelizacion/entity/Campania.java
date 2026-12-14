package com.petsalud.fidelizacion.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "campanias")
@Relation(itemRelation = "campania", collectionRelation = "campanias")
@Schema(description = "Envío masivo de una notificación a los clientes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Campania {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Schema(example = "CAMPANIA_ADOPCION")
    private TipoNotificacion tipo;

    @Schema(example = "Jornada de adopción en Providencia")
    private String titulo;

    @Column(length = 1000)
    @Schema(example = "Este sábado 20 de diciembre te esperamos de 10:00 a 14:00 en nuestra sucursal Providencia")
    private String mensaje;

    @Schema(description = "Clientes que la recibieron", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer destinatarios;

    @Schema(type = "string", example = "2026-12-14T10:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;
}
