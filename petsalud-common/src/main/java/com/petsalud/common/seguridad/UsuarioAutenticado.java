package com.petsalud.common.seguridad;

import java.security.Principal;

/** Usuario extraído de un JWT válido: id, email y rol. */
public record UsuarioAutenticado(Long id, String email, String rol) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
