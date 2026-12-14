package com.petsalud.fidelizacion.dto;

/** Vista mínima de un usuario recibida desde ms-usuarios. */
public record UsuarioResumen(Long id, String email, String nombre, String apellido, String rol, boolean activo,
                             boolean recibirPromociones) {
}
