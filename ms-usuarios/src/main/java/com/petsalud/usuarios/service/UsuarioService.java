package com.petsalud.usuarios.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    static final int LARGO_MINIMO_PASSWORD = 8;
    private static final String PATRON_EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Registro público: siempre crea un CLIENTE y exige el consentimiento explícito para tratar sus datos. */
    @Transactional
    public Usuario registrarCliente(RegistroRequest solicitud) {
        if (!Boolean.TRUE.equals(solicitud.aceptaPoliticaPrivacidad())) {
            throw new IllegalArgumentException("Debe aceptar la política de tratamiento de datos personales para registrarse");
        }
        Usuario usuario = Usuario.builder()
                .email(solicitud.email()).password(solicitud.password())
                .nombre(solicitud.nombre()).apellido(solicitud.apellido())
                .telefono(solicitud.telefono()).direccion(solicitud.direccion())
                .rol(Rol.CLIENTE)
                .recibirPromociones(!Boolean.FALSE.equals(solicitud.recibirPromociones()))
                .fechaConsentimiento(LocalDateTime.now())
                .build();
        return guardarNuevo(usuario);
    }

    /** Alta de personal o clientes por un ADMIN (permite cualquier rol). */
    @Transactional
    public Usuario crearConRol(Usuario usuario) {
        if (usuario.getRol() == null) {
            throw new IllegalArgumentException("Debe indicar el rol del usuario");
        }
        usuario.setId(null);
        usuario.setActivo(true);
        return guardarNuevo(usuario);
    }

    private Usuario guardarNuevo(Usuario usuario) {
        if (usuario.getEmail() == null || !usuario.getEmail().trim().matches(PATRON_EMAIL)) {
            throw new IllegalArgumentException("Email inválido");
        }
        if (usuario.getPassword() == null || usuario.getPassword().length() < LARGO_MINIMO_PASSWORD) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + LARGO_MINIMO_PASSWORD + " caracteres");
        }
        String email = usuario.getEmail().trim().toLowerCase();
        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("El email ya está registrado");
        }
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public Optional<Usuario> obtener(Long id) {
        return usuarioRepository.findById(id);
    }

    public Usuario obtenerObligatorio(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    public List<Usuario> listar(Rol rol) {
        return rol == null ? usuarioRepository.findAll() : usuarioRepository.findByRolAndActivoTrue(rol);
    }

    /** Actualiza datos de contacto. Email, contraseña y rol no se cambian por esta vía. */
    @Transactional
    public Usuario actualizarPerfil(Long id, ActualizarPerfilRequest cambios) {
        Usuario usuario = obtenerObligatorio(id);
        if (!usuario.isActivo()) {
            throw new IllegalStateException("La cuenta fue eliminada y no se puede modificar");
        }
        if (cambios.nombre() != null) usuario.setNombre(cambios.nombre());
        if (cambios.apellido() != null) usuario.setApellido(cambios.apellido());
        if (cambios.telefono() != null) usuario.setTelefono(cambios.telefono());
        if (cambios.direccion() != null) usuario.setDireccion(cambios.direccion());
        if (cambios.recibirPromociones() != null) usuario.setRecibirPromociones(cambios.recibirPromociones());
        return usuarioRepository.save(usuario);
    }

    /**
     * Supresión de datos: se anonimiza en vez de borrar, porque el historial clínico de las mascotas
     * debe conservarse; queda sin datos que identifiquen a la persona y la cuenta no puede volver a iniciar sesión.
     */
    @Transactional
    public Usuario anonimizar(Long id) {
        Usuario usuario = obtenerObligatorio(id);
        usuario.setEmail("eliminado-" + id + "@anonimo.petsalud.cl");
        usuario.setNombre("Titular eliminado");
        usuario.setApellido(null);
        usuario.setTelefono(null);
        usuario.setDireccion(null);
        usuario.setRecibirPromociones(false);
        usuario.setActivo(false);
        usuario.setPassword(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
        return usuarioRepository.save(usuario);
    }
}
