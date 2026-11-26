package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExpedienteMedicoService - registros completos y firmados por veterinario")
class ExpedienteMedicoServiceImplTest {

    @Mock private ExpedienteMedicoRepository expedienteRepository;
    @Mock private MascotaRepository mascotaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private ExpedienteMedicoServiceImpl expedienteService;

    private final Mascota mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());

    @Test
    @DisplayName("Agrega un registro completo: asigna mascota, veterinario y fecha")
    void agregarRegistroCompleto() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(DatosPrueba.veterinario()));
        when(expedienteRepository.save(any(ExpedienteMedico.class))).thenAnswer(inv -> inv.getArgument(0));

        ExpedienteMedico registro = expedienteService.agregarRegistro(1L, 10L, DatosPrueba.expedienteCompleto());

        assertThat(registro.esCompleto()).isTrue();
        assertThat(registro.getMascota()).isEqualTo(mascota);
        assertThat(registro.getVeterinario().getEmail()).isEqualTo(DatosPrueba.EMAIL_VETERINARIO);
        assertThat(registro.getFecha()).isNotNull();
    }

    @Test
    @DisplayName("Error: registro sin diagnóstico/tratamiento es rechazado antes de consultar la BD")
    void registroIncompleto() {
        ExpedienteMedico incompleto = DatosPrueba.expedienteCompleto();
        incompleto.setDiagnostico(null);

        assertThatThrownBy(() -> expedienteService.agregarRegistro(1L, 10L, incompleto))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("diagnóstico");
        assertThatThrownBy(() -> expedienteService.agregarRegistro(1L, 10L, null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(mascotaRepository, expedienteRepository);
    }

    @Test
    @DisplayName("Error (accesibilidad): un CLIENTE no puede firmar un registro médico")
    void soloVeterinarioPuedeFirmar() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));

        assertThatThrownBy(() -> expedienteService.agregarRegistro(1L, 1L, DatosPrueba.expedienteCompleto()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("VETERINARIO");
        verify(expedienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: mascota o veterinario inexistentes")
    void recursosInexistentes() {
        when(mascotaRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> expedienteService.agregarRegistro(9L, 10L, DatosPrueba.expedienteCompleto()))
                .isInstanceOf(RecursoNoEncontradoException.class);

        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> expedienteService.agregarRegistro(1L, 9L, DatosPrueba.expedienteCompleto()))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Consulta el historial de una mascota y un registro por id")
    void consultas() {
        ExpedienteMedico e = DatosPrueba.expedienteCompleto();
        when(expedienteRepository.findByMascotaId(1L)).thenReturn(List.of(e));
        when(expedienteRepository.findById(3L)).thenReturn(Optional.of(e));

        assertThat(expedienteService.listarRegistrosPorMascota(1L)).containsExactly(e);
        assertThat(expedienteService.obtenerRegistroPorId(3L)).contains(e);
    }

    @Test
    @DisplayName("Elimina un registro existente; error si no existe")
    void eliminar() {
        when(expedienteRepository.existsById(3L)).thenReturn(true);
        expedienteService.eliminarRegistro(3L);
        verify(expedienteRepository).deleteById(3L);

        when(expedienteRepository.existsById(4L)).thenReturn(false);
        assertThatThrownBy(() -> expedienteService.eliminarRegistro(4L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(expedienteRepository, never()).deleteById(4L);
    }
}
