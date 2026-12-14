package com.petsalud.usuarios.service;

import com.petsalud.common.pruebas.ComoUsuarioFactory;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.MascotaRepository;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MascotaService - registro, validaciones y control por dueño")
class MascotaServiceTest {

    @Mock private MascotaRepository mascotas;
    @Mock private UsuarioRepository usuarios;
    @InjectMocks private MascotaService service;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private Mascota nueva() {
        return Mascota.builder().nombre("Luna").especie("Gato").fechaNacimiento(LocalDate.now().minusYears(1)).build();
    }

    @Test
    @DisplayName("Registra la mascota a nombre de un cliente activo")
    void registrar() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(Datos.ana()));
        when(mascotas.save(any(Mascota.class))).thenAnswer(i -> i.getArgument(0));
        Mascota m = service.registrar(5L, nueva());
        assertThat(m.getPropietarioId()).isEqualTo(5L);
        assertThat(m.getEdad()).isEqualTo(1);
    }

    @Test
    @DisplayName("Error: propietario inexistente, que no es cliente o que está inactivo")
    void propietarioInvalido() {
        when(usuarios.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.registrar(9L, nueva())).isInstanceOf(RecursoNoEncontradoException.class);
        when(usuarios.findById(2L)).thenReturn(Optional.of(Datos.usuario(2L, "vet@petsalud.cl", Rol.VETERINARIO)));
        assertThatThrownBy(() -> service.registrar(2L, nueva())).hasMessageContaining("cliente activo");
        Usuario inactiva = Datos.ana();
        inactiva.setActivo(false);
        when(usuarios.findById(5L)).thenReturn(Optional.of(inactiva));
        assertThatThrownBy(() -> service.registrar(5L, nueva())).hasMessageContaining("cliente activo");
    }

    @Test
    @DisplayName("Error: falta nombre o especie, o la fecha de nacimiento es futura")
    void validaciones() {
        Mascota sinNombre = nueva(); sinNombre.setNombre(" ");
        Mascota sinEspecie = nueva(); sinEspecie.setEspecie(null);
        Mascota futura = nueva(); futura.setFechaNacimiento(LocalDate.now().plusDays(1));
        assertThatThrownBy(() -> service.registrar(5L, sinNombre)).hasMessageContaining("nombre");
        assertThatThrownBy(() -> service.registrar(5L, sinEspecie)).hasMessageContaining("especie");
        assertThatThrownBy(() -> service.registrar(5L, futura)).hasMessageContaining("futura");
        assertThatThrownBy(() -> service.registrar(5L, null)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(usuarios, mascotas);
    }

    @Test
    @DisplayName("IDOR corregido: un CLIENTE no puede leer ni modificar la mascota de otro cliente")
    void controlPorDueno() {
        when(mascotas.findById(1L)).thenReturn(Optional.of(Datos.firulais()));
        ComoUsuarioFactory.iniciarSesion(6L, "CLIENTE");
        assertThatThrownBy(() -> service.obtener(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.actualizar(1L, nueva())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listarPorPropietario(5L)).isInstanceOf(AccessDeniedException.class);

        ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
        assertThat(service.obtener(1L).getNombre()).isEqualTo("Firulais");
        ComoUsuarioFactory.iniciarSesion(2L, "VETERINARIO");
        assertThat(service.obtener(1L)).isNotNull();
    }

    @Test
    @DisplayName("Actualiza el perfil conservando el propietario")
    void actualizar() {
        Mascota f = Datos.firulais();
        when(mascotas.findById(1L)).thenReturn(Optional.of(f));
        when(mascotas.save(f)).thenReturn(f);
        ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
        Mascota r = service.actualizar(1L, nueva());
        assertThat(r.getNombre()).isEqualTo("Luna");
        assertThat(r.getPropietarioId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("Listados, eliminación y errores 404")
    void listadosYEliminar() {
        ComoUsuarioFactory.iniciarSesion(1L, "ADMIN");
        when(mascotas.findAll()).thenReturn(List.of(Datos.firulais()));
        when(mascotas.findByPropietario_Id(5L)).thenReturn(List.of(Datos.firulais()));
        when(mascotas.existsById(1L)).thenReturn(true);
        when(mascotas.existsById(9L)).thenReturn(false);
        when(mascotas.findById(9L)).thenReturn(Optional.empty());
        assertThat(service.listarTodas()).hasSize(1);
        assertThat(service.listarPorPropietario(5L)).hasSize(1);
        service.eliminar(1L);
        verify(mascotas).deleteById(1L);
        assertThatThrownBy(() -> service.eliminar(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.obtenerSinControl(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThat(Mascota.builder().build().getEdad()).isNull();
        assertThat(Mascota.builder().build().getPropietarioId()).isNull();
    }
}
