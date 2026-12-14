package com.petsalud.comercial.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas", indexes = @Index(name = "idx_venta_cliente", columnList = "clienteId"))
@Relation(itemRelation = "venta", collectionRelation = "ventas")
@Schema(description = "Venta de productos a un cliente en una sucursal")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    static final BigDecimal PESOS_POR_PUNTO = BigDecimal.valueOf(1000);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Cliente (ms-usuarios)", example = "5")
    private Long clienteId;

    @Schema(description = "Usuario que registró la venta (el propio cliente en compras en línea)", example = "3", accessMode = Schema.AccessMode.READ_ONLY)
    private Long registradaPor;

    @ManyToOne(optional = false)
    private Sucursal sucursal;

    @Schema(type = "string", example = "2026-12-14T12:30:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "venta_id")
    @Builder.Default
    private List<VentaDetalle> detalles = new ArrayList<>();

    @Schema(example = "31980", accessMode = Schema.AccessMode.READ_ONLY)
    private BigDecimal total;

    @Schema(description = "1 punto por cada $1.000", example = "31", accessMode = Schema.AccessMode.READ_ONLY)
    private int puntosGanados;

    @Schema(description = "Los puntos ya se acreditaron en ms-fidelizacion", accessMode = Schema.AccessMode.READ_ONLY)
    private boolean puntosAcreditados;

    public BigDecimal calcularTotal() {
        return detalles.stream().map(VentaDetalle::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Programa de puntos: 1 punto por cada $1.000 del total. */
    public static int calcularPuntos(BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return 0;
        }
        return total.divideToIntegralValue(PESOS_POR_PUNTO).intValue();
    }
}
