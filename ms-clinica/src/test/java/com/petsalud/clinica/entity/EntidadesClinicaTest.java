package com.petsalud.clinica.entity;

import com.petsalud.clinica.Datos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Reglas de negocio de las entidades clínicas")
class EntidadesClinicaTest {

    @ParameterizedTest
    @ValueSource(strings = {"completada", " Completada ", "COMPLETADA"})
    @DisplayName("El estado se interpreta sin importar mayúsculas ni espacios")
    void estadoDesdeTexto(String valor) {
        assertThat(EstadoCita.desdeTexto(valor)).isEqualTo(EstadoCita.COMPLETADA);
    }

    @Test
    @DisplayName("Estado vacío o inexistente -> IllegalArgumentException (400)")
    void estadoInvalido() {
        assertThatThrownBy(() -> EstadoCita.desdeTexto(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EstadoCita.desdeTexto(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EstadoCita.desdeTexto("PERDIDA")).hasMessageContaining("Valores permitidos");
    }

    @Test
    @DisplayName("Solo una cita AGENDADA cambia de estado; COMPLETADA y CANCELADA son finales")
    void transiciones() {
        Cita c = Datos.cita(1L, EstadoCita.AGENDADA);
        assertThat(c.estaActiva()).isTrue();
        assertThatThrownBy(() -> c.cambiarEstado(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> c.cambiarEstado(EstadoCita.AGENDADA)).isInstanceOf(IllegalStateException.class);
        c.cambiarEstado(EstadoCita.COMPLETADA);
        assertThat(c.estaActiva()).isFalse();
        assertThatThrownBy(() -> c.cambiarEstado(EstadoCita.CANCELADA)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("La superposición considera la duración del servicio")
    void superposicion() {
        Cita cirugia = Datos.cita(1L, EstadoCita.AGENDADA);
        cirugia.setTipoServicio(TipoServicio.CIRUGIA);
        assertThat(cirugia.fin()).isEqualTo(Datos.MARTES.atTime(12, 0));
        assertThat(cirugia.seSuperponeCon(Datos.MARTES.atTime(11, 30), Datos.MARTES.atTime(12, 0))).isTrue();
        assertThat(cirugia.seSuperponeCon(Datos.MARTES.atTime(12, 0), Datos.MARTES.atTime(12, 30))).isFalse();
        cirugia.setTipoServicio(null);
        assertThat(cirugia.duracionMinutos()).isEqualTo(30);
    }

    @Test
    @DisplayName("Cada tipo de registro médico exige su información clínica")
    void validarRegistro() {
        ExpedienteMedico ok = Datos.vacuna(1L);
        assertThatCode(ok::validar).doesNotThrowAnyException();

        assertThatThrownBy(() -> ExpedienteMedico.builder().descripcion("x").build().validar()).hasMessageContaining("tipo");
        assertThatThrownBy(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.CONTROL).descripcion(" ").build().validar())
                .hasMessageContaining("descripción");
        assertThatThrownBy(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.CONSULTA).descripcion("x").diagnostico("y").build().validar())
                .hasMessageContaining("diagnóstico y tratamiento");
        assertThatThrownBy(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.CIRUGIA).descripcion("x").build().validar())
                .hasMessageContaining("diagnóstico y tratamiento");
        assertThatThrownBy(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.LABORATORIO).descripcion("x").build().validar())
                .hasMessageContaining("resultado");
        assertThatThrownBy(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.DESPARASITACION).descripcion("x").build().validar())
                .hasMessageContaining("próxima dosis");
        assertThatCode(() -> ExpedienteMedico.builder().tipo(TipoRegistroClinico.LABORATORIO).descripcion("x")
                .resultadoLaboratorio("Normal").build().validar()).doesNotThrowAnyException();
    }
}
