package com.petsalud.usuarios.security;

import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.common.seguridad.UsuarioInactivoException;
import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Seguridad de ms-usuarios: carga para login y verificación del usuario del token")
class SeguridadUsuariosTest {

    @Mock private UsuarioRepository repo;

    @Test
    @DisplayName("UserDetails: email normalizado, rol como autoridad y cuenta anonimizada deshabilitada")
    void userDetails() {
        UsuarioDetailsService s = new UsuarioDetailsService(repo);
        when(repo.findByEmail("ana@mail.cl")).thenReturn(Optional.of(Datos.ana()));
        var d = s.loadUserByUsername("  ANA@mail.cl ");
        assertThat(d.getAuthorities()).extracting(Object::toString).containsExactly("CLIENTE");
        assertThat(d.isEnabled()).isTrue();

        Usuario baja = Datos.pedro();
        baja.setActivo(false);
        when(repo.findByEmail("pedro@mail.cl")).thenReturn(Optional.of(baja));
        assertThat(s.loadUserByUsername("pedro@mail.cl").isEnabled()).isFalse();

        when(repo.findByEmail("")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> s.loadUserByUsername(null)).isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    @DisplayName("Verificador: devuelve el rol vigente; usuario inactivo, inexistente o con otro email -> rechazado")
    void verificador() {
        VerificadorUsuarioBd v = new VerificadorUsuarioBd(repo);
        Usuario degradado = Datos.usuario(2L, "vet@petsalud.cl", Rol.CLIENTE);
        when(repo.findById(2L)).thenReturn(Optional.of(degradado));
        assertThat(v.verificar(new UsuarioAutenticado(2L, "vet@petsalud.cl", "VETERINARIO")).rol()).isEqualTo("CLIENTE");

        assertThatThrownBy(() -> v.verificar(new UsuarioAutenticado(2L, "otro@petsalud.cl", "CLIENTE")))
                .isInstanceOf(UsuarioInactivoException.class);
        degradado.setActivo(false);
        assertThatThrownBy(() -> v.verificar(new UsuarioAutenticado(2L, "vet@petsalud.cl", "CLIENTE")))
                .isInstanceOf(UsuarioInactivoException.class);
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> v.verificar(new UsuarioAutenticado(9L, "x", "CLIENTE"))).isInstanceOf(UsuarioInactivoException.class);
        UsuarioAutenticado servicio = new UsuarioAutenticado(0L, "ms-clinica", "SERVICIO");
        assertThat(v.verificar(servicio)).isSameAs(servicio);
    }
}
