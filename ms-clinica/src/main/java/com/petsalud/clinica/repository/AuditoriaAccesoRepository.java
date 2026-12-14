package com.petsalud.clinica.repository;

import com.petsalud.clinica.entity.AuditoriaAcceso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaAccesoRepository extends JpaRepository<AuditoriaAcceso, Long> {
    List<AuditoriaAcceso> findByMascotaIdOrderByFechaDesc(Long mascotaId);
    List<AuditoriaAcceso> findAllByOrderByFechaDesc();
}
