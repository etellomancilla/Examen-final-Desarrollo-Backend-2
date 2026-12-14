package com.petsalud.common.seguridad;

/** El usuario del token fue eliminado, anonimizado o desactivado. */
public class UsuarioInactivoException extends RuntimeException {
    public UsuarioInactivoException(String mensaje) {
        super(mensaje);
    }
}
