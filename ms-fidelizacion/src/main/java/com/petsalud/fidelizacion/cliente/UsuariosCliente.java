package com.petsalud.fidelizacion.cliente;

import com.petsalud.common.integracion.ClienteServicio;
import com.petsalud.common.seguridad.JwtService;
import com.petsalud.fidelizacion.dto.UsuarioResumen;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Consulta a ms-usuarios los destinatarios de las campañas y valida clientes. */
@Component
public class UsuariosCliente extends ClienteServicio {

    public UsuariosCliente(RestClient.Builder builder, JwtService jwtService,
                           @Value("${petsalud.servicios.usuarios-url:http://localhost:8081}") String url) {
        super(builder, url, jwtService, "ms-usuarios");
    }

    @Override
    protected String origen() {
        return "ms-fidelizacion";
    }

    public UsuarioResumen obtener(Long id) {
        return get("/api/internal/usuarios/{id}", UsuarioResumen.class, id);
    }

    /** Clientes activos; con soloPromociones, solo los que aceptan comunicaciones comerciales. */
    public List<UsuarioResumen> clientes(boolean soloPromociones) {
        return get("/api/internal/usuarios?promociones={p}", new ParameterizedTypeReference<List<UsuarioResumen>>() { }, soloPromociones);
    }
}
