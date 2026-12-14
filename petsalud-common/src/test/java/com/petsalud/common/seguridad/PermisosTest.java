package com.petsalud.common.seguridad;

import com.petsalud.common.pruebas.ComoUsuarioFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Permisos y control de acceso por dueño de los datos")
class PermisosTest {

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Sin sesión: no hay usuario ni roles")
    void sinSesion() {
        assertThat(Permisos.usuarioActual()).isEmpty();
        assertThat(Permisos.tieneAlgunRol(Roles.ADMIN)).isFalse();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("x", "y"));
        assertThat(Permisos.esAdmin()).isFalse();
        assertThat(Permisos.usuarioActual()).isEmpty();
    }

    @Test
    @DisplayName("Con sesión: expone el usuario del token y sus roles")
    void conSesion() {
        ComoUsuarioFactory.iniciarSesion(2L, Roles.VETERINARIO);
        assertThat(Permisos.usuarioActual()).get().extracting(UsuarioAutenticado::id).isEqualTo(2L);
        assertThat(Permisos.esPersonalClinico()).isTrue();
        assertThat(Permisos.esCliente()).isFalse();
        assertThat(Permisos.esAdmin()).isFalse();
    }

    @Test
    @DisplayName("Un principal que no es UsuarioAutenticado no se expone como usuario actual")
    void otroPrincipal() {
        TestingAuthenticationToken t = new TestingAuthenticationToken("texto", null, "ADMIN");
        SecurityContextHolder.getContext().setAuthentication(t);
        assertThat(Permisos.usuarioActual()).isEmpty();
        assertThat(Permisos.esAdmin()).isTrue();
    }

    @Test
    @DisplayName("CLIENTE accede a su propio id; al de otro -> 403 (IDOR)")
    void clienteDueno() {
        ComoUsuarioFactory.iniciarSesion(5L, Roles.CLIENTE);
        assertThatCode(() -> Permisos.verificarAccesoAUsuario(5L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Permisos.verificarAccesoAUsuario(6L))
                .isInstanceOf(AccessDeniedException.class).hasMessageContaining("propios datos");
    }

    @Test
    @DisplayName("El personal de la clínica no tiene restricción por dueño; un CLIENTE sin id identificable es rechazado")
    void personalYClienteSinId() {
        ComoUsuarioFactory.iniciarSesion(3L, Roles.RECEPCIONISTA);
        assertThatCode(() -> Permisos.verificarAccesoAUsuario(99L)).doesNotThrowAnyException();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("x", null, Roles.CLIENTE));
        assertThatThrownBy(() -> Permisos.verificarAccesoAUsuario(5L)).isInstanceOf(AccessDeniedException.class);
    }
}
