package com.petsalud.backendpetsalud.entity;

import com.petsalud.backendpetsalud.DatosPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Entidad ExpedienteMedico")
class ExpedienteMedicoTest {

    private ExpedienteMedico expedienteCompletoConRelaciones() {
        ExpedienteMedico e = DatosPrueba.expedienteCompleto();
        e.setMascota(DatosPrueba.mascota(1L, DatosPrueba.cliente()));
        e.setVeterinario(DatosPrueba.veterinario());
        e.setFecha(LocalDateTime.now());
        return e;
    }

    @Test
    @DisplayName("Un registro con descripción, diagnóstico, tratamiento, mascota, veterinario y fecha es completo")
    void registroCompleto() {
        ExpedienteMedico e = expedienteCompletoConRelaciones();
        assertThat(e.tieneDatosClinicosCompletos()).isTrue();
        assertThat(e.esCompleto()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Error: diagnóstico vacío hace el registro incompleto")
    void diagnosticoVacio(String diagnostico) {
        ExpedienteMedico e = expedienteCompletoConRelaciones();
        e.setDiagnostico(diagnostico);
        assertThat(e.tieneDatosClinicosCompletos()).isFalse();
        assertThat(e.esCompleto()).isFalse();
    }

    @Test
    @DisplayName("Error: sin tratamiento el registro es incompleto")
    void sinTratamiento() {
        ExpedienteMedico e = expedienteCompletoConRelaciones();
        e.setTratamiento(null);
        assertThat(e.esCompleto()).isFalse();
    }

    @Test
    @DisplayName("Error: sin descripción de la consulta el registro es incompleto")
    void sinDescripcion() {
        ExpedienteMedico e = expedienteCompletoConRelaciones();
        e.setDescripcion("");
        assertThat(e.esCompleto()).isFalse();
    }

    @Test
    @DisplayName("Error: sin veterinario responsable no es completo (trazabilidad)")
    void sinVeterinario() {
        ExpedienteMedico e = expedienteCompletoConRelaciones();
        e.setVeterinario(null);
        assertThat(e.tieneDatosClinicosCompletos()).isTrue();
        assertThat(e.esCompleto()).isFalse();
    }

    @Test
    @DisplayName("Error: sin mascota o sin fecha no es completo")
    void sinMascotaOFecha() {
        ExpedienteMedico sinMascota = expedienteCompletoConRelaciones();
        sinMascota.setMascota(null);
        ExpedienteMedico sinFecha = expedienteCompletoConRelaciones();
        sinFecha.setFecha(null);
        assertThat(sinMascota.esCompleto()).isFalse();
        assertThat(sinFecha.esCompleto()).isFalse();
    }

    @Test
    @DisplayName("El historial se acumula en la mascota y el registro queda firmado por un VETERINARIO")
    void historialEnMascota() {
        Mascota mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        ExpedienteMedico e1 = expedienteCompletoConRelaciones();
        ExpedienteMedico e2 = expedienteCompletoConRelaciones();
        mascota.agregarExpediente(e1);
        mascota.agregarExpediente(e2);

        assertThat(mascota.getExpedientesMedicos()).hasSize(2).allMatch(e -> e.getMascota() == mascota);
        assertThat(e1.getVeterinario().tieneRol(Rol.VETERINARIO)).isTrue();
        assertThat(mascota.toString()).doesNotContain("Gastroenteritis"); // historial excluido de toString
    }
}
