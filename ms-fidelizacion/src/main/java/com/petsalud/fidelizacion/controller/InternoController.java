package com.petsalud.fidelizacion.controller;

import com.petsalud.fidelizacion.dto.NotificacionInternaRequest;
import com.petsalud.fidelizacion.dto.PuntosInternoRequest;
import com.petsalud.fidelizacion.entity.Notificacion;
import com.petsalud.fidelizacion.entity.Recompensa;
import com.petsalud.fidelizacion.service.NotificacionService;
import com.petsalud.fidelizacion.service.RecompensaService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;

/** Endpoints para ms-comercial y ms-clinica (rol SERVICIO). El gateway no los expone. */
@Hidden
@RestController
@RequestMapping("/api/internal")
public class InternoController {

    private final RecompensaService recompensas;
    private final NotificacionService notificaciones;

    public InternoController(RecompensaService recompensas, NotificacionService notificaciones) {
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    @PostMapping("/puntos")
    public Recompensa acreditar(@RequestBody PuntosInternoRequest r) {
        return recompensas.acumular(r.usuarioId(), r.puntos() == null ? 0 : r.puntos(), r.origen(), r.descripcion(), r.referencia());
    }

    @PostMapping("/notificaciones")
    public Notificacion notificar(@RequestBody NotificacionInternaRequest r) {
        return notificaciones.enviar(r.usuarioId(), r.tipo(), r.titulo(), r.mensaje());
    }
}
