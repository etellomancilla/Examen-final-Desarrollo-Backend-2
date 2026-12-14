package com.petsalud.clinica.service;

import com.petsalud.clinica.cliente.UsuariosCliente;
import com.petsalud.clinica.dto.ExpedienteRequest;
import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.entity.AuditoriaAcceso;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.TipoRegistroClinico;
import com.petsalud.clinica.repository.AuditoriaAccesoRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Historial médico digital. Cada lectura, creación o eliminación queda auditada.
 * El dueño de la mascota puede consultar su historial (derecho de acceso); el resto del personal no clínico, no.
 */
@Service
public class ExpedienteService {

    private final ExpedienteMedicoRepository expedientes;
    private final AuditoriaAccesoRepository auditoria;
    private final UsuariosCliente usuarios;
    private final Clock reloj;

    public ExpedienteService(ExpedienteMedicoRepository expedientes, AuditoriaAccesoRepository auditoria,
                             UsuariosCliente usuarios, Clock reloj) {
        this.expedientes = expedientes;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    /** Lo firma el veterinario autenticado: el id del firmante no se acepta desde el cuerpo de la petición. */
    @Transactional
    public ExpedienteMedico registrar(ExpedienteRequest r) {
        UsuarioAutenticado veterinario = Permisos.usuarioActual().orElseThrow(() -> new AccessDeniedException("Sin sesión"));
        if (r.mascotaId() == null) {
            throw new IllegalArgumentException("mascotaId es obligatorio");
        }
        ExpedienteMedico registro = r.aEntidad();
        registro.validar();
        MascotaResumen mascota = usuarios.mascota(r.mascotaId());
        registro.setClienteId(mascota.propietarioId());
        registro.setVeterinarioId(veterinario.id());
        registro.setFecha(LocalDateTime.now(reloj));
        ExpedienteMedico guardado = expedientes.save(registro);
        auditar(guardado.getMascotaId(), guardado.getId(), AuditoriaAcceso.Accion.CREACION);
        return guardado;
    }

    public ExpedienteMedico obtener(Long id) {
        ExpedienteMedico e = expedientes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Registro médico no encontrado"));
        verificarAcceso(e.getClienteId());
        auditar(e.getMascotaId(), e.getId(), AuditoriaAcceso.Accion.LECTURA);
        return e;
    }

    public List<ExpedienteMedico> historial(Long mascotaId, TipoRegistroClinico tipo) {
        if (Permisos.esCliente()) {
            verificarAcceso(usuarios.mascota(mascotaId).propietarioId());
        }
        auditar(mascotaId, null, AuditoriaAcceso.Accion.LECTURA);
        return tipo == null ? expedientes.findByMascotaIdOrderByFechaDesc(mascotaId)
                : expedientes.findByMascotaIdAndTipoOrderByFechaDesc(mascotaId, tipo);
    }

    public List<ExpedienteMedico> todos() {
        return expedientes.findAll();
    }

    @Transactional
    public void eliminar(Long id) {
        ExpedienteMedico e = expedientes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Registro médico no encontrado"));
        expedientes.delete(e);
        auditar(e.getMascotaId(), id, AuditoriaAcceso.Accion.ELIMINACION);
    }

    public List<AuditoriaAcceso> auditoria(Long mascotaId) {
        return mascotaId == null ? auditoria.findAllByOrderByFechaDesc() : auditoria.findByMascotaIdOrderByFechaDesc(mascotaId);
    }

    private void verificarAcceso(Long clienteId) {
        if (Permisos.esCliente()) {
            Permisos.verificarAccesoAUsuario(clienteId);
        } else if (!Permisos.esPersonalClinico()) {
            throw new AccessDeniedException("Solo el personal clínico o el dueño de la mascota pueden ver el historial");
        }
    }

    private void auditar(Long mascotaId, Long expedienteId, AuditoriaAcceso.Accion accion) {
        Permisos.usuarioActual().ifPresent(u -> auditoria.save(AuditoriaAcceso.builder().mascotaId(mascotaId)
                .expedienteId(expedienteId).usuarioId(u.id()).rol(u.rol()).accion(accion).fecha(LocalDateTime.now(reloj)).build()));
    }
}
