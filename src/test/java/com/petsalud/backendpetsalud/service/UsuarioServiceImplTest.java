package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsuarioService - registro seguro de usuarios")
class UsuarioServiceImplTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // costo bajo: pruebas rápidas
    @InjectMocks private UsuarioServiceImpl usuarioService;

    private Usuario solicitud;

    @BeforeEach
    void setUp() {
        solicitud = Usuario.builder().email("Nuevo@PetSalud.cl").password("ClaveSegura1").nombre("Nuevo").build();
    }

    @Test
    @DisplayName("Riesgo corregido: la contraseña se almacena con hash BCrypt, nunca en texto plano")
    void passwordCifrada() {
        when(usuarioRepository.findByEmail("nuevo@petsalud.cl")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario guardado = usuarioService.registrarUsuario(solicitud);

        assertThat(guardado.getPassword()).isNotEqualTo("ClaveSegura1").startsWith("$2a$");
        assertThat(passwordEncoder.matches("ClaveSegura1", guardado.getPassword())).isTrue();
        assertThat(guardado.getEmail()).isEqualTo("nuevo@petsalud.cl");
    }

    @Test
    @DisplayName("Riesgo corregido: el registro público ignora un rol ADMIN enviado por el cliente")
    void registroPublicoFuerzaRolCliente() {
        solicitud.setRol(Rol.ADMIN);
        when(usuarioRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(usuarioService.registrarUsuario(solicitud).getRol()).isEqualTo(Rol.CLIENTE);
    }

    @Test
    @DisplayName("El alta administrativa respeta el rol indicado (VETERINARIO)")
    void altaAdministrativaConRol() {
        solicitud.setRol(Rol.VETERINARIO);
        when(usuarioRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(usuarioService.crearUsuarioConRol(solicitud).getRol()).isEqualTo(Rol.VETERINARIO);
    }

    @Test
    @DisplayName("Error: alta administrativa sin rol")
    void altaSinRol() {
        assertThatThrownBy(() -> usuarioService.crearUsuarioConRol(solicitud))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("rol");
    }

    @Test
    @DisplayName("Error: email duplicado")
    void emailDuplicado() {
        when(usuarioRepository.findByEmail("nuevo@petsalud.cl")).thenReturn(Optional.of(DatosPrueba.cliente()));
        assertThatThrownBy(() -> usuarioService.registrarUsuario(solicitud))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ya está registrado");
        verify(usuarioRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"corta", "1234567"})
    @DisplayName("Error: contraseña nula o menor a 8 caracteres")
    void passwordDebil(String password) {
        solicitud.setPassword(password);
        assertThatThrownBy(() -> usuarioService.registrarUsuario(solicitud))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("8 caracteres");
        verifyNoInteractions(usuarioRepository);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"sin-arroba", "a@b", "con espacio@x.cl"})
    @DisplayName("Error: email inválido")
    void emailInvalido(String email) {
        solicitud.setEmail(email);
        assertThatThrownBy(() -> usuarioService.registrarUsuario(solicitud))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Email inválido");
    }

    @Test
    @DisplayName("Actualizar perfil no modifica email, contraseña ni rol")
    void actualizarNoCambiaCredenciales() {
        Usuario existente = DatosPrueba.cliente();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        Usuario cambios = Usuario.builder().nombre("Ana María").email("hacker@x.cl").password("x").rol(Rol.ADMIN).build();
        Usuario actualizado = usuarioService.actualizarUsuario(1L, cambios);

        assertThat(actualizado.getNombre()).isEqualTo("Ana María");
        assertThat(actualizado.getEmail()).isEqualTo(DatosPrueba.EMAIL_CLIENTE);
        assertThat(actualizado.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(actualizado.getPassword()).isEqualTo("hash");
    }

    @Test
    @DisplayName("Errores: actualizar o eliminar usuario inexistente")
    void inexistente() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        when(usuarioRepository.existsById(9L)).thenReturn(false);
        assertThatThrownBy(() -> usuarioService.actualizarUsuario(9L, solicitud)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> usuarioService.eliminarUsuario(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Consultas y eliminación de usuarios")
    void consultasYEliminacion() {
        Usuario u = DatosPrueba.cliente();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(u));
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_CLIENTE)).thenReturn(Optional.of(u));
        when(usuarioRepository.findAll()).thenReturn(List.of(u));
        when(usuarioRepository.existsById(1L)).thenReturn(true);

        assertThat(usuarioService.obtenerUsuarioPorId(1L)).contains(u);
        assertThat(usuarioService.obtenerUsuarioPorEmail(DatosPrueba.EMAIL_CLIENTE)).contains(u);
        assertThat(usuarioService.listarUsuarios()).containsExactly(u);
        usuarioService.eliminarUsuario(1L);
        verify(usuarioRepository).deleteById(1L);
    }
}
