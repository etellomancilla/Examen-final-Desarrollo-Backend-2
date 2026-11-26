package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CitaService - programación, estados y control de horarios")
class CitaServiceImplTest {

    @Mock private CitaRepository citaRepository;
    @Mock private MascotaRepository mascotaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private CitaServiceImpl citaService;

    private Mascota mascota;
    private Usuario veterinario;
    private LocalDateTime manana;

    @BeforeEach
    void setUp() {
        mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        veterinario = DatosPrueba.veterinario();
        manana = LocalDateTime.now().plusDays(1).withNano(0);
    }

    @Test
    @DisplayName("Agenda una cita válida en estado AGENDADA con mascota y veterinario")
    void agendarCitaExitosa() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstado(10L, manana, EstadoCita.AGENDADA)).thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita cita = citaService.agendarCita(1L, 10L, manana, "Vacuna antirrábica");

        assertThat(cita.getEstado()).isEqualTo(EstadoCita.AGENDADA);
        assertThat(cita.getMascota()).isEqualTo(mascota);
        assertThat(cita.getVeterinario()).isEqualTo(veterinario);
        assertThat(cita.getFechaHora()).isEqualTo(manana);
        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    @DisplayName("Error: conflicto de horario si el veterinario ya tiene una cita en ese bloque")
    void conflictoDeHorario() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstado(10L, manana, EstadoCita.AGENDADA)).thenReturn(true);

        assertThatThrownBy(() -> citaService.agendarCita(1L, 10L, manana, "Control"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ya tiene una cita");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: no se puede agendar con un usuario que no es VETERINARIO")
    void usuarioNoVeterinario() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));

        assertThatThrownBy(() -> citaService.agendarCita(1L, 1L, manana, "Control"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("VETERINARIO");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: fecha pasada o nula")
    void fechaPasada() {
        assertThatThrownBy(() -> citaService.agendarCita(1L, 10L, LocalDateTime.now().minusHours(1), "Control"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("futura");
        assertThatThrownBy(() -> citaService.agendarCita(1L, 10L, null, "Control"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(mascotaRepository, citaRepository);
    }

    @Test
    @DisplayName("Error: motivo vacío")
    void motivoVacio() {
        assertThatThrownBy(() -> citaService.agendarCita(1L, 10L, manana, " "))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("motivo");
        assertThatThrownBy(() -> citaService.agendarCita(1L, 10L, manana, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Error: mascota o veterinario inexistente")
    void recursosInexistentes() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> citaService.agendarCita(99L, 10L, manana, "Control"))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Mascota no encontrada");

        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> citaService.agendarCita(1L, 99L, manana, "Control"))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Veterinario no encontrado");
    }

    @Test
    @DisplayName("Actualiza el estado de AGENDADA a COMPLETADA")
    void actualizarEstado() {
        Cita cita = DatosPrueba.cita(5L, mascota, veterinario);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(cita)).thenReturn(cita);

        Cita resultado = citaService.actualizarEstadoCita(5L, "Completada");

        assertThat(resultado.getEstado()).isEqualTo(EstadoCita.COMPLETADA);
    }

    @Test
    @DisplayName("Error: estado inválido no consulta la base de datos")
    void actualizarEstadoInvalido() {
        assertThatThrownBy(() -> citaService.actualizarEstadoCita(5L, "Perdida"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(citaRepository);
    }

    @Test
    @DisplayName("Error: actualizar estado de una cita inexistente")
    void actualizarCitaInexistente() {
        when(citaRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> citaService.actualizarEstadoCita(5L, "Completada"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Defecto corregido: cancelar marca la cita como CANCELADA y NO la elimina")
    void cancelarNoElimina() {
        Cita cita = DatosPrueba.cita(5L, mascota, veterinario);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita cancelada = citaService.cancelarCita(5L);

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).save(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo(EstadoCita.CANCELADA);
        assertThat(cancelada.getEstado()).isEqualTo(EstadoCita.CANCELADA);
        verify(citaRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Error: cancelar cita inexistente o ya completada")
    void cancelarErrores() {
        when(citaRepository.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> citaService.cancelarCita(7L)).isInstanceOf(RecursoNoEncontradoException.class);

        Cita completada = DatosPrueba.cita(8L, mascota, veterinario);
        completada.completar();
        when(citaRepository.findById(8L)).thenReturn(Optional.of(completada));
        assertThatThrownBy(() -> citaService.cancelarCita(8L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Consultas por id, mascota, veterinario y rango de fechas delegan en el repositorio")
    void consultas() {
        Cita cita = DatosPrueba.cita(5L, mascota, veterinario);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.findByMascotaId(1L)).thenReturn(List.of(cita));
        when(citaRepository.findByVeterinarioId(10L)).thenReturn(List.of(cita));
        LocalDateTime fin = manana.plusDays(7);
        when(citaRepository.findByFechaHoraBetween(manana, fin)).thenReturn(List.of(cita));

        assertThat(citaService.obtenerCitaPorId(5L)).contains(cita);
        assertThat(citaService.listarCitasPorMascota(1L)).containsExactly(cita);
        assertThat(citaService.listarCitasPorVeterinario(10L)).containsExactly(cita);
        assertThat(citaService.listarCitasEntreFechas(manana, fin)).containsExactly(cita);
    }

    @Test
    @DisplayName("Error: rango de fechas invertido o incompleto")
    void rangoInvalido() {
        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(manana, manana.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(null, manana))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(manana, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
