package com.petsalud.backendpetsalud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

/**
 * Autenticación: usuario (email) + contraseña vía HTTP Basic, contraseñas con BCrypt.
 * Autorización: reglas por rol (CLIENTE, VETERINARIO, ADMIN) para cada recurso de la API.
 * Las reglas se evalúan en orden: primero las más específicas.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final String CLIENTE = "CLIENTE";
    static final String VETERINARIO = "VETERINARIO";
    static final String ADMIN = "ADMIN";

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST stateless autenticada por cabecera Authorization (no por cookie de sesión):
                // CSRF no aplica. Con CSRF activo, todo POST/PUT/DELETE respondía 403.
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // ---- Público ----
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/registro").permitAll()
                        .requestMatchers("/error").permitAll()

                        // ---- Usuarios: solo administración ----
                        .requestMatchers("/api/usuarios/**").hasAuthority(ADMIN)

                        // ---- Expedientes médicos: información sensible ----
                        .requestMatchers(HttpMethod.DELETE, "/api/expedientes/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/expedientes/**").hasAnyAuthority(VETERINARIO, ADMIN)

                        // ---- Citas ----
                        .requestMatchers(HttpMethod.POST, "/api/citas").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/citas/*/estado").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/citas/veterinario/**", "/api/citas/entre-fechas")
                            .hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers("/api/citas/**").authenticated()

                        // ---- Mascotas ----
                        .requestMatchers(HttpMethod.DELETE, "/api/mascotas/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/mascotas/**").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/mascotas/**").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers("/api/mascotas/**").authenticated()

                        // ---- Productos: catálogo para autenticados; gestión e inventario solo ADMIN ----
                        .requestMatchers(HttpMethod.GET, "/api/productos/stock-bajo").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/productos/**").authenticated()
                        .requestMatchers("/api/productos/**").hasAuthority(ADMIN)

                        // ---- Ventas ----
                        .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/ventas").hasAuthority(ADMIN)
                        .requestMatchers("/api/ventas/**").authenticated()

                        // ---- Notificaciones y recompensas: las emite/elimina la clínica ----
                        .requestMatchers(HttpMethod.POST, "/api/notificaciones/**", "/api/recompensas/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/notificaciones/**", "/api/recompensas/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/notificaciones/**", "/api/recompensas/**").authenticated()

                        // ---- Cualquier otra ruta requiere autenticación ----
                        .anyRequest().authenticated()
                )
                .userDetailsService(usuarioDetailsService)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(withDefaults());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
