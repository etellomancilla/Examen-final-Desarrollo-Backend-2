package com.petsalud.backendpetsalud.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.petsalud.backendpetsalud.DatosPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Entidad Mascota")
class MascotaTest {

    @Test
    @DisplayName("Se asigna a un propietario y la relación queda sincronizada en ambos lados")
    void asignacionAPropietario() {
        Usuario cliente = DatosPrueba.cliente();
        Mascota mascota = DatosPrueba.mascota(1L, cliente);

        assertThat(mascota.getPropietario()).isEqualTo(cliente);
        assertThat(cliente.getMascotas()).containsExactly(mascota);
    }

    @Test
    @DisplayName("Un propietario puede tener múltiples mascotas")
    void multiplesMascotasPorPropietario() {
        Usuario cliente = DatosPrueba.cliente();
        Mascota m1 = DatosPrueba.mascota(1L, cliente);
        Mascota m2 = DatosPrueba.mascota(2L, cliente);
        m2.setNombre("Michi");

        assertThat(cliente.getMascotas()).hasSize(2).contains(m1, m2);
    }

    @Test
    @DisplayName("Asignar dos veces el mismo propietario no duplica la mascota")
    void asignacionIdempotente() {
        Usuario cliente = DatosPrueba.cliente();
        Mascota mascota = DatosPrueba.mascota(1L, cliente);
        mascota.asignarPropietario(cliente);
        assertThat(cliente.getMascotas()).hasSize(1);
    }

    @Test
    @DisplayName("Cambiar de propietario retira la mascota del propietario anterior")
    void cambioDePropietario() {
        Usuario anterior = DatosPrueba.cliente();
        Usuario nuevo = DatosPrueba.otroCliente();
        Mascota mascota = DatosPrueba.mascota(1L, anterior);

        mascota.asignarPropietario(nuevo);

        assertThat(anterior.getMascotas()).isEmpty();
        assertThat(nuevo.getMascotas()).containsExactly(mascota);
        assertThat(mascota.getPropietario()).isEqualTo(nuevo);
    }

    @Test
    @DisplayName("Quitar el propietario (null) deja la mascota sin dueño")
    void quitarPropietario() {
        Usuario cliente = DatosPrueba.cliente();
        Mascota mascota = DatosPrueba.mascota(1L, cliente);
        mascota.asignarPropietario(null);
        assertThat(mascota.getPropietario()).isNull();
        assertThat(cliente.getMascotas()).isEmpty();
    }

    @Test
    @DisplayName("Consistencia con citas: agregar una cita enlaza la cita con la mascota")
    void consistenciaConCitas() {
        Mascota mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        Cita cita = Cita.builder().motivo("Vacuna").build();

        mascota.agregarCita(cita);

        assertThat(mascota.getCitas()).containsExactly(cita);
        assertThat(cita.getMascota()).isSameAs(mascota);
    }

    @Test
    @DisplayName("Consistencia con fichas: agregar un expediente lo enlaza con la mascota")
    void consistenciaConFichas() {
        Mascota mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        ExpedienteMedico ficha = DatosPrueba.expedienteCompleto();

        mascota.agregarExpediente(ficha);

        assertThat(mascota.getExpedientesMedicos()).containsExactly(ficha);
        assertThat(ficha.getMascota()).isSameAs(mascota);
    }

    @Test
    @DisplayName("La edad se calcula a partir de la fecha de nacimiento")
    void calculoDeEdad() {
        Mascota mascota = Mascota.builder().fechaNacimiento(LocalDate.now().minusYears(5).minusDays(1)).build();
        assertThat(mascota.getEdad()).isEqualTo(5);
        assertThat(Mascota.builder().build().getEdad()).isNull();
    }

    @Test
    @DisplayName("Defecto corregido: serializar a JSON no produce recursión infinita ni expone la contraseña del dueño")
    void serializacionJsonSegura() throws Exception {
        Usuario cliente = DatosPrueba.cliente();
        Mascota mascota = DatosPrueba.mascota(1L, cliente);
        mascota.agregarCita(DatosPrueba.cita(1L, mascota, DatosPrueba.veterinario()));

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String json = mapper.writeValueAsString(mascota);

        assertThat(json).contains("Firulais").contains("\"edad\":3")
                .doesNotContain("password").doesNotContain("citas");
        assertThatCode(mascota::toString).doesNotThrowAnyException();
    }
}
