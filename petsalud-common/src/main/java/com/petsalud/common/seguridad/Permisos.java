package com.petsalud.common.seguridad;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

/**
 * Consultas sobre el usuario de la petición actual.
 * Se usa para decidir qué enlaces HATEOAS ofrecer y para el control por dueño de los datos.
 */
public final class Permisos {

    private Permisos() {
    }

    public static Optional<UsuarioAutenticado> usuarioActual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.isAuthenticated() && a.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    public static boolean tieneAlgunRol(String... roles) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated()) {
            return false;
        }
        Set<String> buscados = Set.of(roles);
        return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(buscados::contains);
    }

    public static boolean esCliente() {
        return tieneAlgunRol(Roles.CLIENTE);
    }

    public static boolean esAdmin() {
        return tieneAlgunRol(Roles.ADMIN);
    }

    public static boolean esPersonalClinico() {
        return tieneAlgunRol(Roles.VETERINARIO, Roles.ADMIN);
    }

    /**
     * Control de acceso por dueño de los datos (OWASP A01, IDOR): un CLIENTE solo puede operar sobre su propio id.
     * El personal de la clínica no tiene esta restricción.
     */
    public static void verificarAccesoAUsuario(Long usuarioIdSolicitado) {
        if (!esCliente()) {
            return;
        }
        Long idPropio = usuarioActual().map(UsuarioAutenticado::id)
                .orElseThrow(() -> new AccessDeniedException("Acceso denegado"));
        if (!idPropio.equals(usuarioIdSolicitado)) {
            throw new AccessDeniedException("Un cliente solo puede acceder a sus propios datos");
        }
    }
}
