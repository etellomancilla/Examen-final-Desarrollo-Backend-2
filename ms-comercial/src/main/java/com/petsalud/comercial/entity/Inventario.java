package com.petsalud.comercial.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

/** Stock de un producto en una sucursal. */
@Entity
@Table(name = "inventarios", uniqueConstraints = @UniqueConstraint(name = "uk_inventario_producto_sucursal",
        columnNames = {"producto_id", "sucursal_id"}))
@Relation(itemRelation = "inventario", collectionRelation = "inventarios")
@Schema(description = "Stock de un producto en una sucursal, con su umbral de reposición")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @ManyToOne(optional = false)
    private Producto producto;

    @ManyToOne(optional = false)
    private Sucursal sucursal;

    @Schema(description = "Unidades disponibles", example = "25")
    private int stock;

    @Schema(description = "Bajo este stock se genera automáticamente una orden de compra", example = "10")
    private int umbralMinimo;

    @Schema(description = "Unidades a pedir al proveedor en la orden automática", example = "30")
    private int cantidadReposicion;

    /** Control de concurrencia optimista: dos ventas simultáneas del mismo producto en la misma sucursal no se pisan. */
    @Version
    @JsonIgnore
    private Long version;

    public boolean tieneStock(int cantidad) {
        return cantidad > 0 && stock >= cantidad;
    }

    /** Descuenta stock; nunca deja stock negativo. */
    public void descontar(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
        if (!tieneStock(cantidad)) {
            throw new IllegalStateException("Stock insuficiente de " + producto.getNombre() + " en " + sucursal.getNombre()
                    + " (disponible: " + stock + ", solicitado: " + cantidad + ")");
        }
        stock -= cantidad;
    }

    public void reponer(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a reponer debe ser mayor a 0");
        }
        stock += cantidad;
    }

    @Schema(description = "El stock está bajo el umbral mínimo", accessMode = Schema.AccessMode.READ_ONLY)
    public boolean isBajoUmbral() {
        return stock < umbralMinimo;
    }
}
