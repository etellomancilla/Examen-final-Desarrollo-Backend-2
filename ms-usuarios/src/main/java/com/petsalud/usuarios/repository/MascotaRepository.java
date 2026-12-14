package com.petsalud.usuarios.repository;

import com.petsalud.usuarios.entity.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {
    /** El guion bajo fuerza a navegar propietario.id (Mascota también expone getPropietarioId(), que confundía la derivación). */
    List<Mascota> findByPropietario_Id(Long propietarioId);
}
