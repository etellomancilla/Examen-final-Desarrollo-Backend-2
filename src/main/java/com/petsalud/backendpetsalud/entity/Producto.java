package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Relation(itemRelation = "producto", collectionRelation = "productos")
@Schema(description = "Producto disponible para la venta")
@Table(name = "productos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    @Schema(description = "Identificador del producto", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Nombre", example = "Alimento Premium Adulto 3 kg")
    private String nombre;

    @Schema(description = "Descripción", example = "Alimento seco para perros adultos")
    private String descripcion;

    @Schema(description = "Precio unitario en pesos", example = "15990")
    private BigDecimal precio;

    @Schema(description = "Unidades disponibles", example = "25")
    private Integer stock;

    @Schema(description = "Categoría: Medicamentos, Accesorios o Alimentos", example = "Alimentos")
    private String categoria; // Medicamentos, Accesorios, Alimentos

    public boolean tieneStock(int cantidad) {
        return stock != null && cantidad > 0 && stock >= cantidad;
    }

    /** Descuenta stock validando que haya unidades suficientes (nunca deja stock negativo). */
    public void descontarStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a descontar debe ser mayor a 0");
        }
        if (!tieneStock(cantidad)) {
            throw new IllegalStateException("Stock insuficiente para el producto " + nombre
                    + " (disponible: " + (stock == null ? 0 : stock) + ", solicitado: " + cantidad + ")");
        }
        this.stock = stock - cantidad;
    }

    /** Alerta de reabastecimiento: stock por debajo del umbral indicado. */
    public boolean requiereReabastecimiento(int umbral) {
        return stock == null || stock < umbral;
    }
}
