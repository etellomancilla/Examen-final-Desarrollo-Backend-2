package com.petsalud.fidelizacion.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.fidelizacion.cliente.UsuariosCliente;
import com.petsalud.fidelizacion.dto.SaldoPuntos;
import com.petsalud.fidelizacion.entity.OrigenPuntos;
import com.petsalud.fidelizacion.entity.Recompensa;
import com.petsalud.fidelizacion.entity.TipoMovimiento;
import com.petsalud.fidelizacion.repository.RecompensaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecompensaService {

    private final RecompensaRepository repo;
    private final UsuariosCliente usuarios;

    public RecompensaService(RecompensaRepository repo, UsuariosCliente usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    /**
     * Acredita puntos. Es idempotente por referencia: si ms-comercial reintenta "venta-12",
     * se devuelve el movimiento ya registrado y no se suman los puntos dos veces.
     */
    @Transactional
    public Recompensa acumular(Long usuarioId, int puntos, OrigenPuntos origen, String descripcion, String referencia) {
        if (usuarioId == null || puntos <= 0) {
            throw new IllegalArgumentException("Se requiere el cliente y una cantidad de puntos mayor a 0");
        }
        if (referencia != null) {
            Optional<Recompensa> existente = repo.findByReferencia(referencia);
            if (existente.isPresent()) {
                return existente.get();
            }
        }
        return repo.save(Recompensa.builder().usuarioId(usuarioId).puntos(puntos).tipo(TipoMovimiento.ACUMULACION)
                .origen(origen == null ? OrigenPuntos.BONIFICACION : origen).descripcion(descripcion)
                .referencia(referencia).fecha(LocalDateTime.now()).build());
    }

    /** Bonificación manual del ADMIN: valida en ms-usuarios que el cliente exista y esté activo. */
    @Transactional
    public Recompensa bonificar(Long usuarioId, Integer puntos, String descripcion) {
        if (!usuarios.obtener(usuarioId).activo()) {
            throw new IllegalArgumentException("El cliente no está activo");
        }
        return acumular(usuarioId, puntos == null ? 0 : puntos, OrigenPuntos.BONIFICACION,
                descripcion == null || descripcion.isBlank() ? "Bonificación" : descripcion, null);
    }

    @Transactional
    public Recompensa canjear(Long usuarioId, Integer puntos, String descripcion) {
        int cantidad = puntos == null ? 0 : puntos;
        if (cantidad <= 0) {
            throw new IllegalArgumentException("Los puntos a canjear deben ser mayores a 0");
        }
        int saldo = saldo(usuarioId).saldo();
        if (cantidad > saldo) {
            throw new IllegalStateException("Saldo insuficiente: tiene " + saldo + " puntos y quiere canjear " + cantidad);
        }
        return repo.save(Recompensa.builder().usuarioId(usuarioId).puntos(cantidad).tipo(TipoMovimiento.CANJE)
                .origen(OrigenPuntos.CANJE).descripcion(descripcion == null || descripcion.isBlank() ? "Canje de puntos" : descripcion)
                .fecha(LocalDateTime.now()).build());
    }

    public SaldoPuntos saldo(Long usuarioId) {
        int acumulados = 0;
        int canjeados = 0;
        for (Recompensa r : repo.findByUsuarioIdOrderByFechaDesc(usuarioId)) {
            if (r.getTipo() == TipoMovimiento.CANJE) {
                canjeados += r.getPuntos();
            } else {
                acumulados += r.getPuntos();
            }
        }
        return new SaldoPuntos(usuarioId, acumulados, canjeados, acumulados - canjeados);
    }

    public List<Recompensa> movimientos(Long usuarioId) {
        return repo.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public List<Recompensa> todos() {
        return repo.findAll();
    }

    public Recompensa obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Movimiento de puntos no encontrado"));
    }
}
