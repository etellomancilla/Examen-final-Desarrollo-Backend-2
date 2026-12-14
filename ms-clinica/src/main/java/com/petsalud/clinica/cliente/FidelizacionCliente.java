package com.petsalud.clinica.cliente;

import com.petsalud.common.integracion.ClienteServicio;
import com.petsalud.common.seguridad.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Acredita puntos por servicios y envía recordatorios a través de ms-fidelizacion. */
@Component
public class FidelizacionCliente extends ClienteServicio {

    public FidelizacionCliente(RestClient.Builder builder, JwtService jwtService,
                               @Value("${petsalud.servicios.fidelizacion-url:http://localhost:8084}") String url) {
        super(builder, url, jwtService, "ms-fidelizacion");
    }

    @Override
    protected String origen() {
        return "ms-clinica";
    }

    public void acreditarPuntos(Long clienteId, int puntos, String descripcion, String referencia) {
        post("/api/internal/puntos", Map.of("usuarioId", clienteId, "puntos", puntos, "origen", "SERVICIO",
                "descripcion", descripcion, "referencia", referencia), Map.class);
    }

    public void notificar(Long usuarioId, String tipo, String titulo, String mensaje) {
        post("/api/internal/notificaciones", Map.of("usuarioId", usuarioId, "tipo", tipo, "titulo", titulo, "mensaje", mensaje), Map.class);
    }
}
