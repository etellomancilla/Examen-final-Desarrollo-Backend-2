package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.TipoMovimientoPuntos;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecompensaServiceImpl implements RecompensaService {

    @Autowired
    private RecompensaRepository recompensaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    public Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa) {
        if (recompensa.getPuntos() == null || recompensa.getPuntos() <= 0) {
            throw new IllegalArgumentException("Los puntos a agregar deben ser mayores a 0");
        }
        Usuario usuario = buscarUsuario(usuarioId);
        recompensa.setUsuario(usuario);
        recompensa.setTipo(TipoMovimientoPuntos.ACUMULACION);
        recompensa.setFecha(LocalDateTime.now());
        return recompensaRepository.save(recompensa);
    }

    @Override
    @Transactional
    public Recompensa canjearPuntos(Long usuarioId, int puntos, String descripcion) {
        if (puntos <= 0) {
            throw new IllegalArgumentException("Los puntos a canjear deben ser mayores a 0");
        }
        Usuario usuario = buscarUsuario(usuarioId);
        int saldo = consultarSaldo(usuarioId).saldo();
        if (puntos > saldo) {
            throw new IllegalStateException("Saldo insuficiente: tiene " + saldo + " puntos y quiere canjear " + puntos);
        }
        return recompensaRepository.save(Recompensa.builder()
                .usuario(usuario)
                .puntos(puntos)
                .tipo(TipoMovimientoPuntos.CANJE)
                .descripcion(descripcion == null || descripcion.isBlank() ? "Canje de puntos" : descripcion)
                .fecha(LocalDateTime.now())
                .build());
    }

    @Override
    public SaldoPuntos consultarSaldo(Long usuarioId) {
        buscarUsuario(usuarioId);
        int acumulados = 0;
        int canjeados = 0;
        for (Recompensa r : recompensaRepository.findByUsuarioId(usuarioId)) {
            int puntos = r.getPuntos() == null ? 0 : r.getPuntos();
            if (r.getTipo() == TipoMovimientoPuntos.CANJE) {
                canjeados += puntos;
            } else {
                acumulados += puntos;
            }
        }
        return new SaldoPuntos(usuarioId, acumulados, canjeados, acumulados - canjeados);
    }

    @Override
    public Optional<Recompensa> obtenerRecompensaPorId(Long id) {
        return recompensaRepository.findById(id);
    }

    @Override
    public List<Recompensa> listarRecompensasPorUsuario(Long usuarioId) {
        return recompensaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Recompensa> listarTodas() {
        return recompensaRepository.findAll();
    }

    @Override
    public void eliminarRecompensa(Long id) {
        if (!recompensaRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Recompensa no encontrada");
        }
        recompensaRepository.deleteById(id);
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}
