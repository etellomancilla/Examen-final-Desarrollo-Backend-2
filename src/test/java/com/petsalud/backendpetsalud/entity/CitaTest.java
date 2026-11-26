package com.petsalud.backendpetsalud.entity;

import com.petsalud.backendpetsalud.DatosPrueba;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Entidad Cita")
class CitaTest {

    private Usuario cliente;
    private Usuario veterinario;
    private Mascota mascota;
    private Cita cita;

    @BeforeEach
    void setUp() {
        cliente = DatosPrueba.cliente();
        veterinario = DatosPrueba.veterinario();
        mascota = DatosPrueba.mascota(1L, cliente);
        cita = DatosPrueba.cita(1L, mascota, veterinario);
    }

    @Nested
    @DisplayName("Programación")
    class Programacion {

        @Test
        @DisplayName("Una cita nueva queda en estado AGENDADA por defecto")
        void citaNuevaQuedaAgendada() {
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.AGENDADA);
            assertThat(cita.estaActiva()).isTrue();
        }

        @Test
        @DisplayName("Conserva fecha, hora y motivo asignados")
        void conservaDatosProgramados() {
            assertThat(cita.getFechaHora()).isAfter(java.time.LocalDateTime.now());
            assertThat(cita.getMotivo()).isEqualTo("Control anual");
        }
    }

    @Nested
    @DisplayName("Cambio de estados")
    class CambioDeEstados {

        @Test
        @DisplayName("AGENDADA -> COMPLETADA es válido")
        void completarCitaAgendada() {
            cita.completar();
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.COMPLETADA);
            assertThat(cita.estaActiva()).isFalse();
        }

        @Test
        @DisplayName("AGENDADA -> CANCELADA es válido")
        void cancelarCitaAgendada() {
            cita.cancelar();
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CANCELADA);
        }

        @Test
        @DisplayName("Error: no se puede cancelar una cita ya COMPLETADA")
        void noSePuedeCancelarCitaCompletada() {
            cita.completar();
            assertThatThrownBy(cita::cancelar)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("COMPLETADA");
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.COMPLETADA);
        }

        @Test
        @DisplayName("Error: una cita CANCELADA no puede completarse")
        void noSePuedeCompletarCitaCancelada() {
            cita.cancelar();
            assertThatThrownBy(cita::completar).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Error: el nuevo estado no puede ser nulo")
        void estadoNuloEsInvalido() {
            assertThatThrownBy(() -> cita.cambiarEstado(null)).isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest(name = "\"{0}\" se interpreta como {1}")
        @CsvSource({"Agendada,AGENDADA", "completada,COMPLETADA", "CANCELADA,CANCELADA", "  Cancelada ,CANCELADA"})
        @DisplayName("El texto del estado se convierte al enum sin importar mayúsculas/espacios")
        void conversionDesdeTexto(String texto, EstadoCita esperado) {
            assertThat(EstadoCita.desdeTexto(texto)).isEqualTo(esperado);
        }

        @ParameterizedTest
        @ValueSource(strings = {"Pendiente", "xyz", "Borrada"})
        @DisplayName("Error: estados fuera del dominio son rechazados")
        void estadosInvalidos(String texto) {
            assertThatThrownBy(() -> EstadoCita.desdeTexto(texto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Estado de cita inválido");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @DisplayName("Error: estado vacío o nulo")
        void estadoVacio(String texto) {
            assertThatThrownBy(() -> EstadoCita.desdeTexto(texto)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Matriz de transiciones: solo AGENDADA puede cambiar")
        void matrizDeTransiciones() {
            assertThat(EstadoCita.AGENDADA.puedeCambiarA(EstadoCita.COMPLETADA)).isTrue();
            assertThat(EstadoCita.AGENDADA.puedeCambiarA(EstadoCita.CANCELADA)).isTrue();
            assertThat(EstadoCita.AGENDADA.puedeCambiarA(EstadoCita.AGENDADA)).isFalse();
            assertThat(EstadoCita.COMPLETADA.puedeCambiarA(EstadoCita.CANCELADA)).isFalse();
            assertThat(EstadoCita.CANCELADA.puedeCambiarA(EstadoCita.AGENDADA)).isFalse();
            assertThat(EstadoCita.AGENDADA.puedeCambiarA(null)).isFalse();
        }
    }

    @Nested
    @DisplayName("Relación con usuarios")
    class RelacionConUsuarios {

        @Test
        @DisplayName("La cita se asocia a un veterinario con rol VETERINARIO")
        void citaAsociadaAVeterinario() {
            assertThat(cita.getVeterinario().tieneRol(Rol.VETERINARIO)).isTrue();
        }

        @Test
        @DisplayName("Desde la cita se llega al propietario (cliente) de la mascota")
        void citaLlegaAlPropietario() {
            assertThat(cita.getMascota().getPropietario()).isEqualTo(cliente);
            assertThat(cita.getMascota().getPropietario().tieneRol(Rol.CLIENTE)).isTrue();
        }

        @Test
        @DisplayName("Defecto corregido: toString() no entra en recursión infinita (Cita <-> Mascota)")
        void toStringSinRecursion() {
            mascota.agregarCita(cita);
            assertThatCode(() -> cita.toString()).doesNotThrowAnyException();
            assertThatCode(() -> cita.hashCode()).doesNotThrowAnyException();
            assertThat(cita.toString()).contains("Control anual");
        }
    }
}
