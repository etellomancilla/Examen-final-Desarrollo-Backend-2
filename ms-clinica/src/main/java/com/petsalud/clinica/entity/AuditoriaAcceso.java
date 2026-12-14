package com.petsalud.clinica.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Registro de quién accedió a información médica sensible, cuándo y qué hizo.
 * Permite responder ante el titular o la autoridad (deber de seguridad y trazabilidad de la Ley de Protección de Datos).
 */
@Entity
@Table(name = "auditoria_accesos")
@Relation(itemRelation = "acceso", collectionRelation = "accesos")
@Schema(description = "Acceso registrado a datos médicos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditoriaAcceso {

    public enum Accion { LECTURA, CREACION, ELIMINACION }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(example = "1")
    private Long mascotaId;

    @Schema(description = "Registro afectado (vacío si se leyó el historial completo)", example = "3")
    private Long expedienteId;

    @Schema(example = "2")
    private Long usuarioId;

    @Schema(example = "VETERINARIO")
    private String rol;

    @Enumerated(EnumType.STRING)
    @Schema(example = "LECTURA")
    private Accion accion;

    @Schema(type = "string", example = "2026-12-21T10:41:00")
    private LocalDateTime fecha;
}
