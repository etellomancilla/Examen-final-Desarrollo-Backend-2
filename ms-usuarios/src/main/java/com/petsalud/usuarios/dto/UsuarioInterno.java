package com.petsalud.usuarios.dto;

import com.petsalud.usuarios.entity.Usuario;

/** Vista mínima de un usuario para otros microservicios (minimización de datos: sin contraseña ni dirección). */
public record UsuarioInterno(Long id, String email, String nombre, String apellido, String rol, boolean activo,
                             boolean recibirPromociones) {

    public static UsuarioInterno de(Usuario u) {
        return new UsuarioInterno(u.getId(), u.getEmail(), u.getNombre(), u.getApellido(), u.getRol().name(),
                u.isActivo(), u.isRecibirPromociones());
    }
}
