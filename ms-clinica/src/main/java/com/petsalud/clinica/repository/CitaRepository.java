package com.petsalud.clinica.repository;

import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {
    List<Cita> findByMascotaIdOrderByFechaHoraDesc(Long mascotaId);
    List<Cita> findByClienteIdOrderByFechaHoraDesc(Long clienteId);
    List<Cita> findByVeterinarioIdOrderByFechaHoraAsc(Long veterinarioId);
    List<Cita> findByFechaHoraBetweenOrderByFechaHoraAsc(LocalDateTime inicio, LocalDateTime fin);

    /** Citas activas del veterinario en un rango (para disponibilidad y choques de horario). */
    List<Cita> findByVeterinarioIdAndEstadoAndFechaHoraBetween(Long veterinarioId, EstadoCita estado, LocalDateTime desde, LocalDateTime hasta);

    List<Cita> findByEstadoAndRecordatorioEnviadoFalseAndFechaHoraBetween(EstadoCita estado, LocalDateTime desde, LocalDateTime hasta);

    List<Cita> findByEstadoAndPuntosAcreditadosFalse(EstadoCita estado);

    /** Servicios más solicitados (citas no canceladas), para los reportes de demanda. */
    @Query("select c.tipoServicio, count(c) from Cita c where c.estado <> com.petsalud.clinica.entity.EstadoCita.CANCELADA "
            + "group by c.tipoServicio order by count(c) desc")
    List<Object[]> contarPorServicio();
}
