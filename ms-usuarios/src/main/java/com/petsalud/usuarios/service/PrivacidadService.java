package com.petsalud.usuarios.service;

import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.MisDatosResponse;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.MascotaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Derechos del titular de los datos (Ley N° 19.628 y Ley N° 21.719 de Protección de Datos Personales):
 * acceso y portabilidad, rectificación, oposición a promociones y supresión.
 */
@Service
public class PrivacidadService {

    private final UsuarioService usuarioService;
    private final MascotaRepository mascotaRepository;

    public PrivacidadService(UsuarioService usuarioService, MascotaRepository mascotaRepository) {
        this.usuarioService = usuarioService;
        this.mascotaRepository = mascotaRepository;
    }

    public MisDatosResponse exportar(Long usuarioId) {
        Usuario usuario = usuarioService.obtenerObligatorio(usuarioId);
        return new MisDatosResponse(usuario, mascotaRepository.findByPropietario_Id(usuarioId),
                usuario.getFechaConsentimiento(), LocalDateTime.now(),
                "El historial clínico de sus mascotas se obtiene en GET /api/expedientes/mascota/{id}");
    }

    public Usuario rectificar(Long usuarioId, ActualizarPerfilRequest cambios) {
        return usuarioService.actualizarPerfil(usuarioId, cambios);
    }

    public Usuario suprimir(Long usuarioId) {
        return usuarioService.anonimizar(usuarioId);
    }
}
