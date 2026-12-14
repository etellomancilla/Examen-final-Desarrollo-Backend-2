package com.petsalud.fidelizacion.security;

import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import com.petsalud.common.seguridad.SeguridadComun;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

import static com.petsalud.common.seguridad.Roles.*;

/** Reglas de autorización de ms-fidelizacion. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtService jwtService, RespuestasSeguridadJson respuestas) throws Exception {
        SeguridadComun.configurarBase(http, jwtService, respuestas, null)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SeguridadComun.RUTAS_DOCUMENTACION).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/internal/**").hasAuthority(SERVICIO)
                        // Recompensas
                        .requestMatchers(HttpMethod.GET, "/api/recompensas").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/recompensas/usuario/*/canje").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/recompensas/usuario/*/bonificacion").hasAuthority(ADMIN)
                        .requestMatchers("/api/recompensas/**").authenticated()
                        // Notificaciones y campañas
                        .requestMatchers("/api/notificaciones/campanias/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/notificaciones/usuario/*").hasAnyAuthority(RECEPCIONISTA, VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/notificaciones/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/notificaciones/**").authenticated()
                        .anyRequest().authenticated());
        return http.build();
    }
}
