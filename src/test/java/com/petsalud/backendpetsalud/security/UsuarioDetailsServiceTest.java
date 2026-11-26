package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsuarioDetailsService - carga de usuarios para autenticación")
class UsuarioDetailsServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private UsuarioDetailsService usuarioDetailsService;

    @Test
    @DisplayName("Carga el usuario por email (sin distinguir mayúsculas) con su rol como autoridad")
    void cargaUsuario() {
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(DatosPrueba.veterinario()));

        UserDetails details = usuarioDetailsService.loadUserByUsername("  VET@petsalud.cl ");

        assertThat(details.getUsername()).isEqualTo(DatosPrueba.EMAIL_VETERINARIO);
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("VETERINARIO");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.isAccountNonExpired()).isTrue();
        assertThat(details.isAccountNonLocked()).isTrue();
        assertThat(details.isCredentialsNonExpired()).isTrue();
        assertThat(((UsuarioDetails) details).getUsuario().getId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Error: email inexistente lanza UsernameNotFoundException con mensaje genérico")
    void usuarioInexistente() {
        when(usuarioRepository.findByEmail("nadie@petsalud.cl")).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail("")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioDetailsService.loadUserByUsername("nadie@petsalud.cl"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Credenciales inválidas")
                .hasMessageNotContaining("nadie");
        assertThatThrownBy(() -> usuarioDetailsService.loadUserByUsername(null))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
