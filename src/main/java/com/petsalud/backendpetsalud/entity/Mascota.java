package com.petsalud.backendpetsalud.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "mascotas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    private String especie;

    private String raza;

    private LocalDate fechaNacimiento;

    private String sexo;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario propietario;

    // Se excluyen de toString/equals/hashCode y de JSON para evitar recursión infinita
    // (Cita -> Mascota -> citas -> Cita -> ...) detectada en las pruebas unitarias.
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Cita> citas = new ArrayList<>();

    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ExpedienteMedico> expedientesMedicos = new ArrayList<>();

    /** Edad en años cumplidos a partir de la fecha de nacimiento (requisito "edad" del perfil). */
    public Integer getEdad() {
        if (fechaNacimiento == null) {
            return null;
        }
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    /** Asigna el propietario manteniendo ambos lados de la relación sincronizados. */
    public void asignarPropietario(Usuario nuevoPropietario) {
        if (this.propietario != null && this.propietario.getMascotas() != null) {
            this.propietario.getMascotas().remove(this);
        }
        this.propietario = nuevoPropietario;
        if (nuevoPropietario != null) {
            if (nuevoPropietario.getMascotas() == null) {
                nuevoPropietario.setMascotas(new ArrayList<>());
            }
            if (!nuevoPropietario.getMascotas().contains(this)) {
                nuevoPropietario.getMascotas().add(this);
            }
        }
    }

    public void agregarCita(Cita cita) {
        cita.setMascota(this);
        citas.add(cita);
    }

    public void agregarExpediente(ExpedienteMedico expediente) {
        expediente.setMascota(this);
        expedientesMedicos.add(expediente);
    }
}
