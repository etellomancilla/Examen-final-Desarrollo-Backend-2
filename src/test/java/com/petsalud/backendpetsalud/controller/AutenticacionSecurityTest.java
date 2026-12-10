package com.petsalud.backendpetsalud.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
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
 * Flujo completo de autenticación JWT en la capa web, sin @WithMockUser:
 * login (email + contraseña BCrypt) -> token -> "Authorization: Bearer" -> filtro JWT -> reglas por rol.
 */
@WebMvcTest(controllers = {AuthController.class, UsuarioController.class, ExpedienteMedicoController.class})
@DisplayName("Autenticación con usuario/contraseña y JWT")
class AutenticacionSecurityTest extends SeguridadWebTestBase {

    private static final String PASSWORD_VET = "ClaveVet2024";
    private static final String PASSWORD_CLIENTE = "ClaveCliente2024";

    @MockBean private UsuarioService usuarioService;
    @MockBean private ExpedienteMedicoService expedienteService;

    @Value("${petsalud.jwt.secret}") private String secreto;

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(4);

    @BeforeEach
    void usuariosConPasswordCifrada() {
        Usuario vet = DatosPrueba.veterinario();
        vet.setPassword(bcrypt.encode(PASSWORD_VET));
        Usuario cliente = DatosPrueba.cliente();
        cliente.setPassword(bcrypt.encode(PASSWORD_CLIENTE));
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(vet));
        when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
    }

    private String login(String email, String password) throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode nodo = objectMapper.readTree(json);
        return nodo.get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @Nested
    @DisplayName("Login: POST /api/auth/login")
    class Login {

        @Test
        @DisplayName("Credenciales correctas -> 200 con token Bearer, vigencia, email y rol")
        void loginCorrecto() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"VET@petsalud.cl\",\"password\":\"" + PASSWORD_VET + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tipo").value("Bearer"))
                    .andExpect(jsonPath("$.token", matchesPattern("^[\\w-]+\\.[\\w-]+\\.[\\w-]+$"))) // header.payload.firma
                    .andExpect(jsonPath("$.expiraEnSegundos").value(3600))
                    .andExpect(jsonPath("$.email").value(DatosPrueba.EMAIL_VETERINARIO))
                    .andExpect(jsonPath("$.rol").value("VETERINARIO"));
        }

        @Test
        @DisplayName("Contraseña incorrecta -> 401 con mensaje genérico")
        void passwordIncorrecta() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"vet@petsalud.cl\",\"password\":\"otraClave\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"))
                    .andExpect(jsonPath("$.token").doesNotExist());
        }

        @Test
        @DisplayName("Email inexistente -> 401 con el MISMO mensaje (no permite enumerar usuarios)")
        void usuarioInexistente() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nadie@petsalud.cl\",\"password\":\"x\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
        }

        @Test
        @DisplayName("Defecto corregido: una contraseña guardada en texto plano no permite iniciar sesión")
        void passwordTextoPlano() throws Exception {
            Usuario vet = DatosPrueba.veterinario();
            vet.setPassword(PASSWORD_VET); // así la guardaba el código original
            when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(vet));

            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"vet@petsalud.cl\",\"password\":\"" + PASSWORD_VET + "\"}"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Email o contraseña vacíos -> 400")
        void camposVacios() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"\",\"password\":\"x\"}")).andExpect(status().isBadRequest());
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"vet@petsalud.cl\"}")).andExpect(status().isBadRequest());
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"password\":\"x\"}")).andExpect(status().isBadRequest());
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"vet@petsalud.cl\",\"password\":\" \"}")).andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("Uso del token en recursos protegidos")
    class UsoDelToken {

        @Test
        @DisplayName("Token válido -> 200 e identifica al usuario y su rol")
        void tokenValido() throws Exception {
            String token = login(DatosPrueba.EMAIL_VETERINARIO, PASSWORD_VET);

            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value(DatosPrueba.EMAIL_VETERINARIO))
                    .andExpect(jsonPath("$.roles", contains("VETERINARIO")));
        }

        @Test
        @DisplayName("Sin token -> 401 JSON con desafío WWW-Authenticate: Bearer")
        void sinToken() throws Exception {
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.mensaje", containsString("token Bearer")));
        }

        @Test
        @DisplayName("Token mal formado -> 401 con error=\"invalid_token\"")
        void tokenMalFormado() throws Exception {
            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer esto.no.esUnJWT"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")))
                    .andExpect(jsonPath("$.mensaje").value("Token inválido o expirado"));
            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer "))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Token adulterado (se cambia el rol en el payload sin re-firmar) -> 401")
        void tokenAdulterado() throws Exception {
            String token = login(DatosPrueba.EMAIL_CLIENTE, PASSWORD_CLIENTE);
            String[] partes = token.split("\\.");
            String payload = new String(java.util.Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8)
                    .replace("\"CLIENTE\"", "\"ADMIN\"");
            String adulterado = partes[0] + "."
                    + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                    + "." + partes[2];

            mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(adulterado)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Token expirado -> 401")
        void tokenExpirado() throws Exception {
            Instant hace2h = Instant.now().minusSeconds(7200);
            String expirado = Jwts.builder().issuer("petsalud-backend").subject(DatosPrueba.EMAIL_VETERINARIO)
                    .issuedAt(Date.from(hace2h)).expiration(Date.from(hace2h.plusSeconds(3600)))
                    .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8))).compact();

            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(expirado)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
        }

        @Test
        @DisplayName("Token firmado con otra clave (falsificado) -> 401")
        void tokenOtraClave() throws Exception {
            String falso = Jwts.builder().issuer("petsalud-backend").subject(DatosPrueba.EMAIL_VETERINARIO)
                    .expiration(Date.from(Instant.now().plusSeconds(3600)))
                    .signWith(Keys.hmacShaKeyFor("clave-de-un-atacante-0123456789-abcdefghij".getBytes(StandardCharsets.UTF_8)))
                    .compact();

            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(falso)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Token válido de un usuario eliminado después del login -> 401")
        void usuarioEliminado() throws Exception {
            String token = login(DatosPrueba.EMAIL_VETERINARIO, PASSWORD_VET);
            when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("HTTP Basic ya no es aceptado: solo JWT -> 401")
        void basicDeshabilitado() throws Exception {
            mockMvc.perform(get("/api/auth/me").with(httpBasic(DatosPrueba.EMAIL_VETERINARIO, PASSWORD_VET)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Autorización por rol usando tokens reales")
    class AutorizacionConToken {

        @Test
        @DisplayName("Token de CLIENTE en expedientes médicos -> 403 JSON")
        void clienteBloqueado() throws Exception {
            String token = login(DatosPrueba.EMAIL_CLIENTE, PASSWORD_CLIENTE);

            mockMvc.perform(get("/api/expedientes/mascota/1").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.mensaje").value("No tiene permisos para acceder a este recurso"));
        }

        @Test
        @DisplayName("Token de VETERINARIO en expedientes médicos -> 200")
        void veterinarioPermitido() throws Exception {
            String token = login(DatosPrueba.EMAIL_VETERINARIO, PASSWORD_VET);
            when(expedienteService.listarRegistrosPorMascota(1L)).thenReturn(List.of(DatosPrueba.expedienteCompleto()));

            mockMvc.perform(get("/api/expedientes/mascota/1").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.expedientes[0].diagnostico").value("Gastroenteritis"));
        }

        @Test
        @DisplayName("El rol se toma de la BD en cada petición: si el ADMIN degrada al usuario, el token viejo pierde permisos")
        void rolActualizadoDesdeBd() throws Exception {
            String token = login(DatosPrueba.EMAIL_VETERINARIO, PASSWORD_VET);
            Usuario degradado = DatosPrueba.veterinario();
            degradado.setRol(Rol.CLIENTE);
            when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_VETERINARIO)).thenReturn(Optional.of(degradado));

            mockMvc.perform(get("/api/expedientes/mascota/1").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Registro público")
    class Registro {

        @Test
        @DisplayName("Sin token ni CSRF -> 200; ignora el rol ADMIN enviado y no expone la contraseña")
        void registroPublico() throws Exception {
            Usuario guardado = DatosPrueba.usuario(5L, "nueva@petsalud.cl", "Nueva", Rol.CLIENTE);
            guardado.setPassword("$2a$10$hashhashhash");
            when(usuarioService.registrarUsuario(any(Usuario.class))).thenReturn(guardado);

            mockMvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", "nueva@petsalud.cl", "password", "ClaveSegura1", "rol", "ADMIN"))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.rol").value("CLIENTE"))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("Registro con datos inválidos -> 400 con mensaje descriptivo")
        void registroInvalido() throws Exception {
            when(usuarioService.registrarUsuario(any(Usuario.class)))
                    .thenThrow(new IllegalArgumentException("El email ya está registrado"));

            mockMvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"cliente@petsalud.cl\",\"password\":\"ClaveSegura1\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").value("El email ya está registrado"));
        }
    }
}
