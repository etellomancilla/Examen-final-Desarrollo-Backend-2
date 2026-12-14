package com.petsalud.fidelizacion.repository;

import com.petsalud.fidelizacion.entity.Recompensa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecompensaRepository extends JpaRepository<Recompensa, Long> {
    List<Recompensa> findByUsuarioIdOrderByFechaDesc(Long usuarioId);
    Optional<Recompensa> findByReferencia(String referencia);
}
