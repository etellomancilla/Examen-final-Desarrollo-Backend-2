package com.petsalud.clinica.security;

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

/** Reglas de autorización de ms-clinica. Los datos médicos son información sensible. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtService jwtService, RespuestasSeguridadJson respuestas) throws Exception {
        SeguridadComun.configurarBase(http, jwtService, respuestas, null)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SeguridadComun.RUTAS_DOCUMENTACION).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        // Administración
                        .requestMatchers("/api/auditoria/**", "/api/reportes/**", "/api/recordatorios/**").hasAuthority(ADMIN)
                        // Citas
                        .requestMatchers(HttpMethod.GET, "/api/citas", "/api/citas/veterinario/**", "/api/citas/entre-fechas")
                            .hasAnyAuthority(VETERINARIO, RECEPCIONISTA, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/citas").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/citas/*/estado").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/citas/*").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        .requestMatchers("/api/citas/**", "/api/veterinarios/**").authenticated()
                        // Expedientes médicos: los firma un veterinario; el dueño puede leer los de su mascota
                        .requestMatchers(HttpMethod.POST, "/api/expedientes").hasAuthority(VETERINARIO)
                        .requestMatchers(HttpMethod.DELETE, "/api/expedientes/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/expedientes").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/expedientes/**").hasAnyAuthority(VETERINARIO, ADMIN, CLIENTE)
                        .anyRequest().authenticated());
        return http.build();
    }
}
