package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Recompensa;

import java.util.List;
import java.util.Optional;

public interface RecompensaService {
    /** Suma puntos al cliente (bonificación manual del ADMIN). */
    Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa);
    /** Descuenta puntos del saldo del cliente si tiene suficientes. */
    Recompensa canjearPuntos(Long usuarioId, int puntos, String descripcion);
    SaldoPuntos consultarSaldo(Long usuarioId);
    Optional<Recompensa> obtenerRecompensaPorId(Long id);
    List<Recompensa> listarRecompensasPorUsuario(Long usuarioId);
    List<Recompensa> listarTodas();
    void eliminarRecompensa(Long id);
}
