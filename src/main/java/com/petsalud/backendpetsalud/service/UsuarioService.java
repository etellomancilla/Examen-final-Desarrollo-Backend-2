package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioService {
    /** Registro público: siempre crea un usuario con rol CLIENTE. */
    Usuario registrarUsuario(Usuario usuario);
    /** Alta administrativa: permite crear VETERINARIO o ADMIN (solo invocable por ADMIN). */
    Usuario crearUsuarioConRol(Usuario usuario);
    Optional<Usuario> obtenerUsuarioPorId(Long id);
    Optional<Usuario> obtenerUsuarioPorEmail(String email);
    Usuario actualizarUsuario(Long id, Usuario usuario);
    void eliminarUsuario(Long id);
    List<Usuario> listarUsuarios();
}
