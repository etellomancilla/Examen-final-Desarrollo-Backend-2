package com.petsalud.comercial.cliente;

import com.petsalud.common.integracion.ClienteServicio;
import com.petsalud.common.seguridad.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Acredita en ms-fidelizacion los puntos ganados por compras. */
@Component
public class FidelizacionCliente extends ClienteServicio {

    public FidelizacionCliente(RestClient.Builder builder, JwtService jwtService,
                               @Value("${petsalud.servicios.fidelizacion-url:http://localhost:8084}") String url) {
        super(builder, url, jwtService, "ms-fidelizacion");
    }

    @Override
    protected String origen() {
        return "ms-comercial";
    }

    public void acreditarPuntos(Long clienteId, int puntos, String descripcion, String referencia) {
        post("/api/internal/puntos", Map.of("usuarioId", clienteId, "puntos", puntos, "origen", "COMPRA",
                "descripcion", descripcion, "referencia", referencia), Map.class);
    }
}
