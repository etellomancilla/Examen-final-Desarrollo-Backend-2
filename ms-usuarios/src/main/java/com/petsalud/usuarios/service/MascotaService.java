package com.petsalud.usuarios.service;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.MascotaRepository;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class MascotaService {

    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    public MascotaService(MascotaRepository mascotaRepository, UsuarioRepository usuarioRepository) {
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Mascota registrar(Long propietarioId, Mascota mascota) {
        validar(mascota);
        Usuario propietario = usuarioRepository.findById(propietarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));
        if (!propietario.tieneRol(Rol.CLIENTE) || !propietario.isActivo()) {
            throw new IllegalArgumentException("El propietario debe ser un cliente activo");
        }
        mascota.setId(null);
        mascota.setPropietario(propietario);
        return mascotaRepository.save(mascota);
    }

    /** Obtiene una mascota; un CLIENTE solo puede ver las suyas (antes cualquier cliente podía leer la de otro por id). */
    public Mascota obtener(Long id) {
        Mascota mascota = obtenerSinControl(id);
        Permisos.verificarAccesoAUsuario(mascota.getPropietarioId());
        return mascota;
    }

    public Mascota obtenerSinControl(Long id) {
        return mascotaRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));
    }

    @Transactional
    public Mascota actualizar(Long id, Mascota cambios) {
        validar(cambios);
        Mascota mascota = obtener(id);
        mascota.setNombre(cambios.getNombre());
        mascota.setEspecie(cambios.getEspecie());
        mascota.setRaza(cambios.getRaza());
        mascota.setFechaNacimiento(cambios.getFechaNacimiento());
        mascota.setSexo(cambios.getSexo());
        return mascotaRepository.save(mascota);
    }

    public void eliminar(Long id) {
        if (!mascotaRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Mascota no encontrada");
        }
        mascotaRepository.deleteById(id);
    }

    public List<Mascota> listarPorPropietario(Long propietarioId) {
        Permisos.verificarAccesoAUsuario(propietarioId);
        return mascotaRepository.findByPropietario_Id(propietarioId);
    }

    public List<Mascota> listarTodas() {
        return mascotaRepository.findAll();
    }

    private void validar(Mascota m) {
        if (m == null || m.getNombre() == null || m.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la mascota es obligatorio");
        }
        if (m.getEspecie() == null || m.getEspecie().isBlank()) {
            throw new IllegalArgumentException("La especie de la mascota es obligatoria");
        }
        if (m.getFechaNacimiento() != null && m.getFechaNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura");
        }
    }
}
