package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Relation(itemRelation = "usuario", collectionRelation = "usuarios")
@Schema(description = "Usuario del sistema (cliente, veterinario o administrador)")
@Table(name = "usuarios")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Schema(description = "Identificador del usuario", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Email, usado como nombre de usuario", example = "ana@mail.cl")
    @Column(nullable = false, unique = true)
    private String email;

    /** Se recibe en el registro, pero nunca se devuelve en las respuestas JSON (hash BCrypt). */
    @Schema(description = "Contraseña (mínimo 8 caracteres). Nunca se devuelve en las respuestas", example = "ClaveSegura2026", accessMode = Schema.AccessMode.WRITE_ONLY)
    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String password;

    @Schema(description = "Nombre", example = "Ana")
    private String nombre;

    @Schema(description = "Apellido", example = "Rojas")
    private String apellido;

    @Schema(description = "Teléfono", example = "+56912345678")
    private String telefono;

    @Schema(description = "Dirección", example = "Av. Siempre Viva 742, Santiago")
    private String direccion;

    @Schema(description = "Rol: CLIENTE, VETERINARIO o ADMIN. En el registro público siempre queda CLIENTE", example = "CLIENTE")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Rol rol;

    // Relaciones (excluidas de JSON/toString/equals para evitar recursión y exposición de datos)
    @OneToMany(mappedBy = "propietario", cascade = CascadeType.ALL)
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<Mascota> mascotas;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<Venta> ventas;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<Recompensa> recompensas;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    @JsonIgnore @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<Notificacion> notificaciones;

    public boolean tieneRol(Rol rolBuscado) {
        return rol == rolBuscado;
    }
}
