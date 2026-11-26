package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Control de acceso a nivel de dato (propiedad del recurso).
 * La autorización por rol decide QUÉ endpoints puede usar cada perfil;
 * esta clase evita que un CLIENTE opere sobre datos de OTRO cliente
 * (p. ej. GET /api/ventas/usuario/{idDeOtro}) — riesgo IDOR / OWASP A01.
 * VETERINARIO y ADMIN no tienen esta restricción.
 */
@Component
public class ControlAccesoPropietario {

    @Autowired
    private UsuarioRepository usuarioRepository;

    public void verificarAccesoAUsuario(Long usuarioIdSolicitado, Authentication autenticacion) {
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new AccessDeniedException("Acceso denegado");
        }
        boolean esCliente = autenticacion.getAuthorities().stream()
                .anyMatch(a -> SecurityConfig.CLIENTE.equals(a.getAuthority()));
        if (!esCliente) {
            return;
        }
        Long idPropio = usuarioRepository.findByEmail(autenticacion.getName())
                .map(Usuario::getId)
                .orElseThrow(() -> new AccessDeniedException("Acceso denegado"));
        if (!idPropio.equals(usuarioIdSolicitado)) {
            throw new AccessDeniedException("Un cliente solo puede acceder a sus propios datos");
        }
    }
}
