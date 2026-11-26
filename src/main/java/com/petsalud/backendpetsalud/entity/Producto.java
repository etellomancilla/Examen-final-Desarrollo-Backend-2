package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    private String descripcion;

    private BigDecimal precio;

    private Integer stock;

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
