package com.petsalud.usuarios.security;

import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import com.petsalud.common.seguridad.SeguridadComun;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static com.petsalud.common.seguridad.Roles.*;

/** Reglas de autorización de ms-usuarios. Las más específicas van primero. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtService jwtService, RespuestasSeguridadJson respuestas,
                                               VerificadorUsuarioBd verificador) throws Exception {
        SeguridadComun.configurarBase(http, jwtService, respuestas, verificador)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SeguridadComun.RUTAS_DOCUMENTACION).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/usuarios/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api").permitAll()
                        // Endpoints internos: solo otros microservicios (token de servicio)
                        .requestMatchers("/api/internal/**").hasAuthority(SERVICIO)
                        // Derechos del titular de los datos
                        .requestMatchers("/api/privacidad/**").authenticated()
                        // Usuarios: la recepción busca clientes; el resto es administración
                        .requestMatchers(HttpMethod.GET, "/api/usuarios").hasAnyAuthority(ADMIN, RECEPCIONISTA)
                        .requestMatchers("/api/usuarios/**").hasAuthority(ADMIN)
                        // Mascotas
                        .requestMatchers(HttpMethod.GET, "/api/mascotas").hasAnyAuthority(VETERINARIO, RECEPCIONISTA, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/mascotas/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/mascotas/**").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/mascotas/**").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        .requestMatchers("/api/mascotas/**").authenticated()
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(UsuarioDetailsService detailsService, PasswordEncoder encoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider();
        proveedor.setUserDetailsService(detailsService);
        proveedor.setPasswordEncoder(encoder);
        return new ProviderManager(proveedor);
    }
}
