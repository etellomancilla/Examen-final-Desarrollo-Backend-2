package com.petsalud.common.seguridad;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración base compartida por todos los microservicios: API stateless con JWT,
 * sin CSRF (no hay cookies de sesión), sin HTTP Basic ni formulario, errores 401/403 en JSON.
 * Cada servicio agrega después sus propias reglas por rol.
 */
public final class SeguridadComun {

    /** Rutas públicas de documentación OpenAPI y Swagger UI. */
    public static final String[] RUTAS_DOCUMENTACION = {"/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**", "/error"};

    private SeguridadComun() {
    }

    public static HttpSecurity configurarBase(HttpSecurity http, JwtService jwtService,
                                              RespuestasSeguridadJson respuestas,
                                              VerificadorUsuarioActivo verificador) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(respuestas).accessDeniedHandler(respuestas))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, verificador), UsernamePasswordAuthenticationFilter.class);
    }
}
