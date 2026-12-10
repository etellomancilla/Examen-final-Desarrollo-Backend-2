package com.petsalud.backendpetsalud.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DTO de entrada")
class SolicitudesTest {

    @Test
    @DisplayName("CitaRequest exige mascota y veterinario")
    void citaRequest() {
        assertThatCode(() -> new CitaRequest(1L, 2L, LocalDateTime.now().plusDays(1), "x").validar()).doesNotThrowAnyException();
        assertThatThrownBy(() -> new CitaRequest(null, 2L, null, null).validar()).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CitaRequest(1L, null, null, null).validar()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ExpedienteRequest exige mascota y veterinario y se convierte en entidad")
    void expedienteRequest() {
        ExpedienteRequest ok = new ExpedienteRequest(1L, 2L, "Consulta", "Otitis", "Gotas");
        assertThatCode(ok::validar).doesNotThrowAnyException();
        assertThat(ok.aEntidad().getDiagnostico()).isEqualTo("Otitis");
        assertThat(ok.aEntidad().tieneDatosClinicosCompletos()).isTrue();
        assertThatThrownBy(() -> new ExpedienteRequest(null, 2L, null, null, null).validar()).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExpedienteRequest(1L, null, null, null, null).validar()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("VentaRequest exige el cliente")
    void ventaRequest() {
        assertThatCode(() -> new VentaRequest(1L, List.of(1L)).validar()).doesNotThrowAnyException();
        assertThatThrownBy(() -> new VentaRequest(null, List.of(1L)).validar()).isInstanceOf(IllegalArgumentException.class);
    }
}
