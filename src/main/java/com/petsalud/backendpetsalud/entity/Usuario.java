package com.petsalud.backendpetsalud.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    /** Se recibe en el registro, pero nunca se devuelve en las respuestas JSON (hash BCrypt). */
    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String password;

    private String nombre;

    private String apellido;

    private String telefono;

    private String direccion;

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
