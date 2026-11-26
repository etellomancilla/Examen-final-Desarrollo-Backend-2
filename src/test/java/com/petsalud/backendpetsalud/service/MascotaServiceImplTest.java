package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MascotaService - registro y asignación a propietarios")
class MascotaServiceImplTest {

    @Mock private MascotaRepository mascotaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private MascotaServiceImpl mascotaService;

    private Mascota nuevaMascota() {
        return Mascota.builder().nombre("Luna").especie("Gato").raza("Siamés")
                .fechaNacimiento(LocalDate.now().minusYears(2)).build();
    }

    @Test
    @DisplayName("Registra una mascota y la asigna al propietario indicado")
    void registrarMascota() {
        Usuario cliente = DatosPrueba.cliente();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota guardada = mascotaService.registrarMascota(nuevaMascota(), 1L);

        assertThat(guardada.getPropietario()).isEqualTo(cliente);
        assertThat(cliente.getMascotas()).contains(guardada);
    }

    @Test
    @DisplayName("Error: propietario inexistente")
    void propietarioInexistente() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> mascotaService.registrarMascota(nuevaMascota(), 99L))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Propietario no encontrado");
        verify(mascotaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: datos obligatorios faltantes o fecha de nacimiento futura")
    void validaciones() {
        Mascota sinNombre = nuevaMascota();
        sinNombre.setNombre(" ");
        Mascota sinEspecie = nuevaMascota();
        sinEspecie.setEspecie(null);
        Mascota futura = nuevaMascota();
        futura.setFechaNacimiento(LocalDate.now().plusDays(1));

        assertThatThrownBy(() -> mascotaService.registrarMascota(sinNombre, 1L)).hasMessageContaining("nombre");
        assertThatThrownBy(() -> mascotaService.registrarMascota(sinEspecie, 1L)).hasMessageContaining("especie");
        assertThatThrownBy(() -> mascotaService.registrarMascota(futura, 1L)).hasMessageContaining("futura");
        assertThatThrownBy(() -> mascotaService.registrarMascota(null, 1L)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(usuarioRepository, mascotaRepository);
    }

    @Test
    @DisplayName("Actualiza el perfil sin cambiar el propietario")
    void actualizarMascota() {
        Usuario cliente = DatosPrueba.cliente();
        Mascota existente = DatosPrueba.mascota(1L, cliente);
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(mascotaRepository.save(existente)).thenReturn(existente);

        Mascota cambios = nuevaMascota();
        Mascota actualizada = mascotaService.actualizarMascota(1L, cambios);

        assertThat(actualizada.getNombre()).isEqualTo("Luna");
        assertThat(actualizada.getEspecie()).isEqualTo("Gato");
        assertThat(actualizada.getPropietario()).isEqualTo(cliente);
    }

    @Test
    @DisplayName("Error: actualizar mascota inexistente")
    void actualizarInexistente() {
        when(mascotaRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> mascotaService.actualizarMascota(5L, nuevaMascota()))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Lista las mascotas de un propietario y obtiene por id")
    void consultas() {
        Mascota m = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        when(mascotaRepository.findByPropietarioId(1L)).thenReturn(List.of(m));
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(m));
        assertThat(mascotaService.listarMascotasPorPropietario(1L)).containsExactly(m);
        assertThat(mascotaService.obtenerMascotaPorId(1L)).contains(m);
    }

    @Test
    @DisplayName("Elimina una mascota existente; error si no existe")
    void eliminar() {
        when(mascotaRepository.existsById(1L)).thenReturn(true);
        mascotaService.eliminarMascota(1L);
        verify(mascotaRepository).deleteById(1L);

        when(mascotaRepository.existsById(2L)).thenReturn(false);
        assertThatThrownBy(() -> mascotaService.eliminarMascota(2L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
