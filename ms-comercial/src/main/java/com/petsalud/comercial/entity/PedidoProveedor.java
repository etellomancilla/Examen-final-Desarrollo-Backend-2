package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/** Orden de compra a un proveedor; se genera sola cuando el stock de una sucursal baja del umbral. */
@Entity
@Table(name = "pedidos_proveedor")
@Relation(itemRelation = "pedido", collectionRelation = "pedidos")
@Schema(description = "Orden de compra a proveedor para reponer stock en una sucursal")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @ManyToOne(optional = false)
    private Producto producto;

    @ManyToOne(optional = false)
    private Sucursal sucursal;

    @ManyToOne
    private Proveedor proveedor;

    @Schema(example = "30")
    private int cantidad;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Schema(example = "PENDIENTE")
    private EstadoPedido estado = EstadoPedido.PENDIENTE;

    @Schema(description = "true si lo generó el sistema al bajar el stock del umbral", example = "true")
    private boolean automatico;

    @Schema(type = "string", example = "2026-12-14T12:30:00")
    private LocalDateTime fechaCreacion;

    @Schema(type = "string", example = "2026-12-16T09:00:00")
    private LocalDateTime fechaRecepcion;

    public void marcarRecibido(LocalDateTime fecha) {
        exigirPendiente();
        estado = EstadoPedido.RECIBIDO;
        fechaRecepcion = fecha;
    }

    public void cancelar() {
        exigirPendiente();
        estado = EstadoPedido.CANCELADO;
    }

    private void exigirPendiente() {
        if (estado != EstadoPedido.PENDIENTE) {
            throw new IllegalStateException("El pedido ya está " + estado);
        }
    }
}
