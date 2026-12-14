package com.petsalud.comercial.repository;

import com.petsalud.comercial.entity.CategoriaProducto;
import com.petsalud.comercial.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByActivoTrueOrderByNombre();
    List<Producto> findByActivoTrueAndCategoriaOrderByNombre(CategoriaProducto categoria);
}
