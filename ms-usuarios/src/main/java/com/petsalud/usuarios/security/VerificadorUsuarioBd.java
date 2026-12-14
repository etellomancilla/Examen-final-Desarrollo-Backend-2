package com.petsalud.usuarios.security;

import com.petsalud.common.seguridad.Roles;
import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.common.seguridad.UsuarioInactivoException;
import com.petsalud.common.seguridad.VerificadorUsuarioActivo;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Component;

/**
 * En ms-usuarios el usuario del token se recarga desde la base de datos en cada petición:
 * si fue eliminado o cambió de rol, el token antiguo deja de servir aquí de inmediato.
 * Los tokens de servicio (rol SERVICIO) no corresponden a un usuario y se aceptan tal cual.
 */
@Component
public class VerificadorUsuarioBd implements VerificadorUsuarioActivo {

    private final UsuarioRepository usuarioRepository;

    public VerificadorUsuarioBd(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UsuarioAutenticado verificar(UsuarioAutenticado delToken) {
        if (Roles.SERVICIO.equals(delToken.rol())) {
            return delToken;
        }
        return usuarioRepository.findById(delToken.id())
                .filter(u -> u.isActivo() && u.getEmail().equals(delToken.email()))
                .map(u -> new UsuarioAutenticado(u.getId(), u.getEmail(), u.getRol().name()))
                .orElseThrow(() -> new UsuarioInactivoException("Usuario inexistente o inactivo"));
    }
}
