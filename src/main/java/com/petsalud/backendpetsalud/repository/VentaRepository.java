package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Las consultas cargan productos y cliente en la misma consulta (@EntityGraph).
 * Sin esto, la lista de productos (@ManyToMany, carga diferida) se intentaba leer al serializar la respuesta,
 * con la sesión de Hibernate ya cerrada (open-in-view=false), y GET /api/ventas respondía 500
 * (LazyInitializationException). El defecto lo detectó la colección de Postman.
 */
@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {

    @EntityGraph(attributePaths = {"productos", "usuario"})
    List<Venta> findByUsuarioId(Long usuarioId);

    @EntityGraph(attributePaths = {"productos", "usuario"})
    List<Venta> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin);

    @Override
    @EntityGraph(attributePaths = {"productos", "usuario"})
    List<Venta> findAll();

    @Override
    @EntityGraph(attributePaths = {"productos", "usuario"})
    Optional<Venta> findById(Long id);
}
