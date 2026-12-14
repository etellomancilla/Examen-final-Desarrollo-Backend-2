package com.petsalud.fidelizacion.datos;

import com.petsalud.fidelizacion.entity.*;
import com.petsalud.fidelizacion.repository.NotificacionRepository;
import com.petsalud.fidelizacion.repository.RecompensaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Datos de demostración: bono de bienvenida para los clientes de demo (ids de ms-usuarios) y los puntos
 * de sus compras anteriores (ventas 1 a 5 de los datos de demostración de ms-comercial).
 */
@Component
@ConditionalOnProperty(name = "petsalud.demo.datos", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private final RecompensaRepository recompensas;
    private final NotificacionRepository notificaciones;

    public DatosDemo(RecompensaRepository recompensas, NotificacionRepository notificaciones) {
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    @Override
    public void run(String... args) {
        if (recompensas.count() > 0) {
            return;
        }
        for (long cliente : new long[]{5L, 6L}) {
            recompensas.save(Recompensa.builder().usuarioId(cliente).puntos(100).tipo(TipoMovimiento.ACUMULACION)
                    .origen(OrigenPuntos.BONIFICACION).descripcion("Bono de bienvenida").referencia("bienvenida-" + cliente)
                    .fecha(LocalDateTime.now()).build());
            notificaciones.save(Notificacion.builder().usuarioId(cliente).tipo(TipoNotificacion.SISTEMA)
                    .titulo("¡Bienvenido a PetSalud!").mensaje("Recibiste 100 puntos de bienvenida").fecha(LocalDateTime.now()).build());
        }
        long[][] compras = {{1, 5, 46}, {2, 6, 19}, {3, 5, 34}, {4, 6, 24}, {5, 5, 24}};
        for (long[] c : compras) {
            recompensas.save(Recompensa.builder().usuarioId(c[1]).puntos((int) c[2]).tipo(TipoMovimiento.ACUMULACION)
                    .origen(OrigenPuntos.COMPRA).descripcion("Puntos por compra #" + c[0]).referencia("venta-" + c[0])
                    .fecha(LocalDateTime.now()).build());
        }
    }
}
