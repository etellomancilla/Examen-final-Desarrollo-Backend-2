package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas derivadas sobre una base H2 en memoria (sin MySQL). */
@DataJpaTest
@DisplayName("CitaRepository - consultas de control de horario (H2)")
class CitaRepositoryTest {

    @Autowired private CitaRepository citaRepository;
    @Autowired private MascotaRepository mascotaRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private Usuario vet;
    private Mascota mascota;
    private final LocalDateTime bloque = LocalDateTime.of(2030, 1, 15, 10, 0);

    @BeforeEach
    void setUp() {
        Usuario cliente = usuarioRepository.save(Usuario.builder().email("c@petsalud.cl").password("x").rol(Rol.CLIENTE).build());
        vet = usuarioRepository.save(Usuario.builder().email("v@petsalud.cl").password("x").rol(Rol.VETERINARIO).build());
        mascota = mascotaRepository.save(Mascota.builder().nombre("Toby").especie("Perro").propietario(cliente).build());
    }

    @Test
    @DisplayName("Detecta conflicto solo con citas AGENDADAS del mismo veterinario y horario")
    void detectaConflicto() {
        citaRepository.save(Cita.builder().mascota(mascota).veterinario(vet).fechaHora(bloque).motivo("A").build());

        assertThat(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstado(vet.getId(), bloque, EstadoCita.AGENDADA)).isTrue();
        assertThat(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstado(vet.getId(), bloque.plusHours(1), EstadoCita.AGENDADA)).isFalse();
    }

    @Test
    @DisplayName("Una cita CANCELADA libera el horario y el estado se persiste como texto")
    void canceladaLiberaHorario() {
        Cita cita = Cita.builder().mascota(mascota).veterinario(vet).fechaHora(bloque).motivo("A").build();
        cita.cancelar();
        citaRepository.save(cita);

        assertThat(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstado(vet.getId(), bloque, EstadoCita.AGENDADA)).isFalse();
        assertThat(citaRepository.findByMascotaId(mascota.getId())).singleElement()
                .extracting(Cita::getEstado).isEqualTo(EstadoCita.CANCELADA);
        assertThat(citaRepository.findByFechaHoraBetween(bloque.minusDays(1), bloque.plusDays(1))).hasSize(1);
    }
}
