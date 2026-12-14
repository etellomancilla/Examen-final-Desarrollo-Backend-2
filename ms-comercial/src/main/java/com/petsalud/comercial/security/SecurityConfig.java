package com.petsalud.comercial.security;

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

/** Reglas de autorización de ms-comercial. El catálogo y las sucursales son públicos; el resto exige JWT. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtService jwtService, RespuestasSeguridadJson respuestas) throws Exception {
        SeguridadComun.configurarBase(http, jwtService, respuestas, null)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SeguridadComun.RUTAS_DOCUMENTACION).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        // Catálogo público
                        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/*", "/api/sucursales", "/api/sucursales/*").permitAll()
                        .requestMatchers("/api/productos/**").hasAnyAuthority(ENCARGADO_INVENTARIO, ADMIN)
                        .requestMatchers("/api/proveedores/**").hasAnyAuthority(ENCARGADO_INVENTARIO, ADMIN)
                        // Inventario: cualquier usuario autenticado puede ver en qué sucursal hay stock de un producto
                        .requestMatchers(HttpMethod.GET, "/api/inventario/producto/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/inventario/sucursal/*").hasAnyAuthority(ENCARGADO_INVENTARIO, RECEPCIONISTA, ADMIN)
                        .requestMatchers("/api/inventario/**").hasAnyAuthority(ENCARGADO_INVENTARIO, ADMIN)
                        .requestMatchers("/api/pedidos/**").hasAnyAuthority(ENCARGADO_INVENTARIO, ADMIN)
                        // Ventas
                        .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/ventas").hasAnyAuthority(RECEPCIONISTA, ADMIN)
                        .requestMatchers("/api/ventas/**").hasAnyAuthority(CLIENTE, RECEPCIONISTA, ADMIN)
                        // Reportes de gestión
                        .requestMatchers("/api/reportes/productos-mas-vendidos").hasAnyAuthority(ENCARGADO_INVENTARIO, ADMIN)
                        .requestMatchers("/api/reportes/**").hasAuthority(ADMIN)
                        .anyRequest().authenticated());
        return http.build();
    }
}
