package com.petsalud.common.seguridad;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtAuthenticationFilter")
class JwtAuthenticationFilterTest {

    private final JwtService jwt = new JwtService(JwtServiceTest.SECRETO, 60);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest peticion(String authorization) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        return req;
    }

    @Test
    @DisplayName("Token válido: autentica con el usuario del token y su rol como autoridad")
    void tokenValido() throws Exception {
        new JwtAuthenticationFilter(jwt, null).doFilter(
                peticion("Bearer " + jwt.generarToken(5L, "ana@mail.cl", "CLIENTE")), new MockHttpServletResponse(), new MockFilterChain());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getPrincipal()).isEqualTo(new UsuarioAutenticado(5L, "ana@mail.cl", "CLIENTE"));
        assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("CLIENTE");
    }

    @Test
    @DisplayName("El verificador puede reemplazar el rol por el vigente en la base de datos")
    void verificadorActualizaRol() throws Exception {
        VerificadorUsuarioActivo degradar = u -> new UsuarioAutenticado(u.id(), u.email(), "CLIENTE");
        new JwtAuthenticationFilter(jwt, degradar).doFilter(
                peticion("Bearer " + jwt.generarToken(2L, "vet@petsalud.cl", "VETERINARIO")), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting(Object::toString).containsExactly("CLIENTE");
    }

    @Test
    @DisplayName("Token inválido o usuario inactivo: no autentica y deja el motivo para la respuesta 401")
    void tokenInvalido() throws Exception {
        MockHttpServletRequest mal = peticion("Bearer esto.no.sirve");
        new JwtAuthenticationFilter(jwt, null).doFilter(mal, new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(mal.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERROR)).isEqualTo("Token inválido o expirado");

        MockHttpServletRequest inactivo = peticion("Bearer " + jwt.generarToken(9L, "x@mail.cl", "CLIENTE"));
        new JwtAuthenticationFilter(jwt, u -> { throw new UsuarioInactivoException("baja"); })
                .doFilter(inactivo, new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(inactivo.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERROR)).isNotNull();
    }

    @Test
    @DisplayName("Sin cabecera o con otro esquema (Basic): la petición sigue como anónima")
    void sinToken() throws Exception {
        new JwtAuthenticationFilter(jwt, null).doFilter(peticion(null), new MockHttpServletResponse(), new MockFilterChain());
        new JwtAuthenticationFilter(jwt, null).doFilter(peticion("Basic YWJjOmRlZg=="), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
