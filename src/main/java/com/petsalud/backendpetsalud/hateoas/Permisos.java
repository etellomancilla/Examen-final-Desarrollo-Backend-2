package com.petsalud.backendpetsalud.hateoas;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

/**
 * Consulta el rol del usuario de la petición actual.
 * Los ensambladores HATEOAS la usan para no ofrecer enlaces que el usuario no puede seguir
 * (por ejemplo, un CLIENTE no recibe el enlace al expediente médico, porque obtendría 403).
 */
public final class Permisos {

    public static final String CLIENTE = "CLIENTE";
    public static final String VETERINARIO = "VETERINARIO";
    public static final String ADMIN = "ADMIN";

    private Permisos() {
    }

    public static boolean tieneAlgunRol(String... roles) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            return false;
        }
        Set<String> buscados = Set.of(roles);
        return autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(buscados::contains);
    }

    public static boolean esPersonalClinico() {
        return tieneAlgunRol(VETERINARIO, ADMIN);
    }

    public static boolean esAdmin() {
        return tieneAlgunRol(ADMIN);
    }
}
