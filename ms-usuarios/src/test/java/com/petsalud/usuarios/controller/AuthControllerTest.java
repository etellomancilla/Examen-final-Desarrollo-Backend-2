package com.petsalud.usuarios.controller;

import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.service.MascotaService;
import com.petsalud.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, InternoController.class})
@DisplayName("Autenticación: login con usuario y contraseña y JWT")
class AuthControllerTest extends UsuariosWebTestBase {

    @MockBean private UsuarioService usuarioService;
    @MockBean private MascotaService mascotaService;

    private Usuario ana;

    @BeforeEach
    void setUp() {
        ana = Datos.ana();
        ana.setPassword(new BCryptPasswordEncoder(4).encode("Cliente2026!"));
        when(usuarioRepository.findByEmail("ana@mail.cl")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(ana));
    }

    private String login(String email, String clave) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + clave + "\"}";
    }

    @Test
    @DisplayName("Credenciales correctas -> 200 con JWT (header.payload.firma), id y rol")
    void loginCorrecto() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("ANA@mail.cl", "Cliente2026!")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token", matchesPattern("^[\\w-]+\\.[\\w-]+\\.[\\w-]+$")))
                .andExpect(jsonPath("$.usuarioId").value(5))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(3600));
    }

    @Test
    @DisplayName("Contraseña incorrecta, email inexistente o cuenta eliminada -> 401 con el mismo mensaje")
    void loginFallido() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("ana@mail.cl", "otra")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("nadie@mail.cl", "x")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
        ana.setActivo(false);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("ana@mail.cl", "Cliente2026!")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Campos vacíos -> 400; HTTP Basic no es aceptado -> 401")
    void entradaInvalida() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"a@b.cl\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/auth/me").with(httpBasic("ana@mail.cl", "Cliente2026!"))).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Con el token emitido, /me identifica al usuario; si después se elimina la cuenta, el token deja de servir")
    void usarToken() throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("ana@mail.cl", "Cliente2026!")))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(json).get("token").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(5)).andExpect(jsonPath("$.rol").value("CLIENTE"));
        ana.setActivo(false);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Endpoints internos: solo con token de servicio; un ADMIN o un cliente -> 403")
    void internos() throws Exception {
        when(usuarioService.obtenerObligatorio(5L)).thenReturn(ana);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(Datos.usuario(1L, "admin@petsalud.cl", Rol.ADMIN)));
        String servicio = "Bearer " + jwtService.generarTokenServicio("ms-clinica");
        mockMvc.perform(get("/api/internal/usuarios/5").header("Authorization", servicio))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("CLIENTE")).andExpect(jsonPath("$.password").doesNotExist());
        mockMvc.perform(get("/api/internal/usuarios/5").header("Authorization", "Bearer " + jwtService.generarToken(1L, "admin@petsalud.cl", "ADMIN")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/internal/usuarios/5")).andExpect(status().isUnauthorized());
    }
}
