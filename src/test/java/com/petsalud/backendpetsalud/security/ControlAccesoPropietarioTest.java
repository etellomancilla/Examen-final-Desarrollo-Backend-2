package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ControlAccesoPropietario - un cliente solo accede a sus propios datos")
class ControlAccesoPropietarioTest {

    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private ControlAccesoPropietario control;

    private Authentication autenticado(String email, String rol) {
        TestingAuthenticationToken token = new TestingAuthenticationToken(email, "x", rol);
        token.setAuthenticated(true);
        return token;
    }

    @Test
    @DisplayName("CLIENTE accede a sus propios datos")
    void clientePropio() {
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_CLIENTE)).thenReturn(Optional.of(DatosPrueba.cliente()));
        assertThatCode(() -> control.verificarAccesoAUsuario(1L, autenticado(DatosPrueba.EMAIL_CLIENTE, "CLIENTE")))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Error: CLIENTE intenta acceder a datos de otro cliente (IDOR)")
    void clienteAjeno() {
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_CLIENTE)).thenReturn(Optional.of(DatosPrueba.cliente()));
        assertThatThrownBy(() -> control.verificarAccesoAUsuario(2L, autenticado(DatosPrueba.EMAIL_CLIENTE, "CLIENTE")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("propios datos");
    }

    @Test
    @DisplayName("VETERINARIO y ADMIN no tienen restricción por propietario")
    void personalClinica() {
        assertThatCode(() -> control.verificarAccesoAUsuario(2L, autenticado(DatosPrueba.EMAIL_VETERINARIO, "VETERINARIO")))
                .doesNotThrowAnyException();
        assertThatCode(() -> control.verificarAccesoAUsuario(2L, autenticado(DatosPrueba.EMAIL_ADMIN, "ADMIN")))
                .doesNotThrowAnyException();
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    @DisplayName("Error: sin autenticación, no autenticado o cliente borrado de la BD")
    void casosDeError() {
        assertThatThrownBy(() -> control.verificarAccesoAUsuario(1L, null)).isInstanceOf(AccessDeniedException.class);
        Authentication noAutenticado = new UsernamePasswordAuthenticationToken(DatosPrueba.EMAIL_CLIENTE, "x");
        assertThatThrownBy(() -> control.verificarAccesoAUsuario(1L, noAutenticado)).isInstanceOf(AccessDeniedException.class);

        when(usuarioRepository.findByEmail("fantasma@petsalud.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> control.verificarAccesoAUsuario(1L, autenticado("fantasma@petsalud.cl", "CLIENTE")))
                .isInstanceOf(AccessDeniedException.class);
    }
}
