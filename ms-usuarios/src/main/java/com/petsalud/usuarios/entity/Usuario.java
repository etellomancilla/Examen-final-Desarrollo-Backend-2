package com.petsalud.usuarios.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Relation(itemRelation = "usuario", collectionRelation = "usuarios")
@Schema(description = "Usuario del sistema: cliente o personal de la clínica")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador", example = "5", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Column(nullable = false, unique = true)
    @Schema(description = "Email (nombre de usuario)", example = "ana.rojas@mail.cl")
    private String email;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    @Schema(description = "Contraseña (mínimo 8 caracteres). Se guarda con BCrypt y nunca se devuelve",
            example = "ClaveSegura2026", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    @Schema(description = "Nombre", example = "Ana")
    private String nombre;

    @Schema(description = "Apellido", example = "Rojas")
    private String apellido;

    @Schema(description = "Teléfono", example = "+56912345678")
    private String telefono;

    @Schema(description = "Dirección", example = "Av. Providencia 1234, Santiago")
    private String direccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Rol del usuario", example = "CLIENTE")
    private Rol rol;

    @Builder.Default
    @Schema(description = "Falso si la cuenta fue eliminada (anonimizada) por su titular", example = "true",
            accessMode = Schema.AccessMode.READ_ONLY)
    private boolean activo = true;

    @Schema(description = "Momento en que aceptó la política de tratamiento de datos (Ley de Protección de Datos Personales)",
            example = "2026-12-01T10:00:00", type = "string", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fechaConsentimiento;

    @Builder.Default
    @Schema(description = "Acepta recibir promociones y campañas (puede oponerse en cualquier momento)", example = "true")
    private boolean recibirPromociones = true;

    @OneToMany(mappedBy = "propietario")
    @Builder.Default
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Mascota> mascotas = new ArrayList<>();

    public boolean tieneRol(Rol buscado) {
        return rol == buscado;
    }
}
