package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Autenticación por usuario y contraseña de punta a punta en la capa web:
 * HTTP Basic -> UsuarioDetailsService -> BCrypt. Sin @WithMockUser: credenciales reales.
 */
@WebMvcTest(controllers = {AuthController.class, UsuarioController.class})
@DisplayName("Autenticación HTTP Basic con usuario y contraseña")
class AutenticacionSecurityTest extends SeguridadWebTestBase {

    @MockBean private UsuarioService usuarioService;

    private void registrarVeterinarioConPassword(String password) {
        Usuario vet = DatosPrueba.veterinario();
        vet.setPassword(new BCryptPasswordEncoder().encode(password));
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(vet));
    }

    @Test
    @DisplayName("Credenciales correctas -> 200 y devuelve email y rol")
    void credencialesCorrectas() throws Exception {
        registrarVeterinarioConPassword("ClaveVet2024");

        mockMvc.perform(get("/api/auth/me").with(httpBasic(DatosPrueba.EMAIL_VETERINARIO, "ClaveVet2024")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(DatosPrueba.EMAIL_VETERINARIO))
                .andExpect(jsonPath("$.roles", contains("VETERINARIO")));
    }

    @Test
    @DisplayName("Contraseña incorrecta -> 401")
    void passwordIncorrecta() throws Exception {
        registrarVeterinarioConPassword("ClaveVet2024");
        mockMvc.perform(get("/api/auth/me").with(httpBasic(DatosPrueba.EMAIL_VETERINARIO, "otraClave")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Usuario inexistente -> 401")
    void usuarioInexistente() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("nadie@petsalud.cl", "x")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Sin credenciales -> 401 con desafío WWW-Authenticate: Basic")
    void sinCredenciales() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Basic")));
    }

    @Test
    @DisplayName("Defecto corregido: una contraseña guardada en texto plano ya no autentica (requiere BCrypt)")
    void passwordTextoPlanoNoAutentica() throws Exception {
        Usuario vet = DatosPrueba.veterinario();
        vet.setPassword("ClaveVet2024"); // así quedaba guardada en el código original
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(vet));

        mockMvc.perform(get("/api/auth/me").with(httpBasic(DatosPrueba.EMAIL_VETERINARIO, "ClaveVet2024")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El registro es público (sin credenciales ni token CSRF) y la respuesta no expone la contraseña")
    void registroPublico() throws Exception {
        Usuario guardado = DatosPrueba.usuario(5L, "nueva@petsalud.cl", "Nueva", Rol.CLIENTE);
        guardado.setPassword("$2a$10$hashhashhash");
        when(usuarioService.registrarUsuario(any(Usuario.class))).thenReturn(guardado);

        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "nueva@petsalud.cl", "password", "ClaveSegura1", "rol", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nueva@petsalud.cl"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("Registro con datos inválidos -> 400 con mensaje descriptivo")
    void registroInvalido() throws Exception {
        when(usuarioService.registrarUsuario(any(Usuario.class)))
                .thenThrow(new IllegalArgumentException("El email ya está registrado"));

        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cliente@petsalud.cl\",\"password\":\"ClaveSegura1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El email ya está registrado"));
    }
}
