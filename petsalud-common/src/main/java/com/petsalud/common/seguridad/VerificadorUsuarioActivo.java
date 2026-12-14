package com.petsalud.common.seguridad;

/**
 * Permite a un microservicio confirmar, en cada petición, que el usuario del token sigue existiendo y conserva su rol.
 * ms-usuarios lo implementa contra su base de datos; los demás servicios confían en el token firmado.
 */
@FunctionalInterface
public interface VerificadorUsuarioActivo {

    /** Devuelve el usuario vigente (con su rol actual) o lanza una excepción si ya no está activo. */
    UsuarioAutenticado verificar(UsuarioAutenticado usuarioDelToken);
}
