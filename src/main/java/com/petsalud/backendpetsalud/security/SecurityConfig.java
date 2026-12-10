package com.petsalud.backendpetsalud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Autenticación: el usuario envía email + contraseña a POST /api/auth/login (verificados con BCrypt)
 * y recibe un JWT firmado; luego lo envía en cada petición como "Authorization: Bearer &lt;token&gt;".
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

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RespuestasSeguridadJson respuestasSeguridad;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST stateless autenticada por cabecera Authorization: Bearer (no por cookie de sesión):
                // CSRF no aplica. Con CSRF activo, todo POST/PUT/DELETE respondía 403.
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // ---- Público ----
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/registro", "/api/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Documentación OpenAPI pública: el contrato no expone datos, solo describe la API
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Punto de entrada HATEOAS: público, los enlaces se filtran según el rol
                        .requestMatchers(HttpMethod.GET, "/api").permitAll()

                        // ---- Usuarios: solo administración ----
                        .requestMatchers("/api/usuarios/**").hasAuthority(ADMIN)

                        // ---- Expedientes médicos: información sensible ----
                        .requestMatchers(HttpMethod.DELETE, "/api/expedientes/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/expedientes/**").hasAnyAuthority(VETERINARIO, ADMIN)

                        // ---- Citas ----
                        .requestMatchers(HttpMethod.GET, "/api/citas").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/citas").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/citas/*/estado").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/citas/veterinario/**", "/api/citas/entre-fechas")
                            .hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers("/api/citas/**").authenticated()

                        // ---- Mascotas ----
                        .requestMatchers(HttpMethod.GET, "/api/mascotas").hasAnyAuthority(VETERINARIO, ADMIN)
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
                        .requestMatchers(HttpMethod.GET, "/api/recompensas").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/recompensas/usuario/*/canje").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/notificaciones/**", "/api/recompensas/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/notificaciones/**", "/api/recompensas/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/notificaciones/**", "/api/recompensas/**").authenticated()

                        // ---- Cualquier otra ruta requiere autenticación ----
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sin HTTP Basic ni formulario: la única forma de autenticarse es con un JWT válido
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(respuestasSeguridad)   // 401 JSON + WWW-Authenticate: Bearer
                        .accessDeniedHandler(respuestasSeguridad))       // 403 JSON
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarioDetailsService),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Verifica email + contraseña (BCrypt) en el login. Oculta si el email existe o no. */
    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider();
        proveedor.setUserDetailsService(usuarioDetailsService);
        proveedor.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(proveedor);
    }
}
