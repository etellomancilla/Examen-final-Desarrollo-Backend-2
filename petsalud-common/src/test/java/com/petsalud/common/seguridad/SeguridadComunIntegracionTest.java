package com.petsalud.common.seguridad;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Mini aplicación que usa la configuración de seguridad común, igual que los microservicios. */
@SpringBootTest(classes = SeguridadComunIntegracionTest.AppPrueba.class)
@AutoConfigureMockMvc
@DisplayName("Seguridad común de punta a punta (JWT + roles + errores JSON)")
class SeguridadComunIntegracionTest {

    @SpringBootApplication(scanBasePackages = "com.petsalud.common")
    static class AppPrueba {
        @Bean
        SecurityFilterChain cadena(HttpSecurity http, JwtService jwt, RespuestasSeguridadJson r) throws Exception {
            SeguridadComun.configurarBase(http, jwt, r, null).authorizeHttpRequests(a -> a
                    .requestMatchers(SeguridadComun.RUTAS_DOCUMENTACION).permitAll()
                    .requestMatchers("/solo-admin").hasAuthority(Roles.ADMIN)
                    .anyRequest().authenticated());
            return http.build();
        }

        @RestController
        static class Controlador {
            @GetMapping("/hola")
            String hola() {
                return "hola " + Permisos.usuarioActual().map(UsuarioAutenticado::email).orElse("?");
            }

            @GetMapping("/solo-admin")
            String admin() {
                return "ok";
            }
        }
    }

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;

    @Test
    @DisplayName("Token válido -> 200; rol sin permiso -> 403 JSON; sin token -> 401 Bearer; token inválido -> 401 invalid_token")
    void cadenaCompleta() throws Exception {
        String cliente = "Bearer " + jwt.generarToken(5L, "ana@mail.cl", Roles.CLIENTE);
        mvc.perform(get("/hola").header("Authorization", cliente)).andExpect(status().isOk())
                .andExpect(content().string("hola ana@mail.cl"));
        mvc.perform(get("/solo-admin").header("Authorization", cliente)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/hola")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get("/hola").header("Authorization", "Bearer x.y.z")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")))
                .andExpect(jsonPath("$.mensaje").value("Token inválido o expirado"));
        mvc.perform(get("/solo-admin").header("Authorization", "Bearer " + jwt.generarToken(1L, "a@p.cl", Roles.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("La documentación OpenAPI es pública y usa el esquema bearerAuth")
    void documentacionPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }
}
