package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "expedientes_medicos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    @Column(length = 2000)
    private String descripcion;

    private String diagnostico;

    @Column(length = 2000)
    private String tratamiento;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;

    /** Un registro clínico está completo si tiene descripción, diagnóstico y tratamiento. */
    public boolean tieneDatosClinicosCompletos() {
        return noVacio(descripcion) && noVacio(diagnostico) && noVacio(tratamiento);
    }

    /** Completo = datos clínicos + mascota + veterinario responsable + fecha. */
    public boolean esCompleto() {
        return tieneDatosClinicosCompletos() && mascota != null && veterinario != null && fecha != null;
    }

    private static boolean noVacio(String valor) {
        return valor != null && !valor.isBlank();
    }
}
