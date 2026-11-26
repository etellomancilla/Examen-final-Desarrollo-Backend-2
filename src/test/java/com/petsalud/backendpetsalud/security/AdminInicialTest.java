package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminInicial - creación segura del primer administrador")
class AdminInicialTest {

    @Mock private UsuarioRepository usuarioRepository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Test
    @DisplayName("Crea el ADMIN con contraseña cifrada cuando la base está vacía")
    void creaAdmin() {
        when(usuarioRepository.count()).thenReturn(0L);
        new AdminInicial(usuarioRepository, encoder, "Admin@PetSalud.cl", "AdminSeguro123").run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getRol()).isEqualTo(Rol.ADMIN);
        assertThat(captor.getValue().getEmail()).isEqualTo("admin@petsalud.cl");
        assertThat(encoder.matches("AdminSeguro123", captor.getValue().getPassword())).isTrue();
    }

    @Test
    @DisplayName("No crea nada si faltan las variables o si ya existen usuarios")
    void noCreaAdmin() {
        new AdminInicial(usuarioRepository, encoder, "", "").run();
        new AdminInicial(usuarioRepository, encoder, "admin@petsalud.cl", " ").run();
        verifyNoInteractions(usuarioRepository);

        when(usuarioRepository.count()).thenReturn(3L);
        new AdminInicial(usuarioRepository, encoder, "admin@petsalud.cl", "AdminSeguro123").run();
        verify(usuarioRepository, never()).save(any());
    }
}
