package com.petsalud.comercial.cliente;

import com.petsalud.comercial.dto.UsuarioResumen;
import com.petsalud.common.integracion.ClienteServicio;
import com.petsalud.common.seguridad.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Valida en ms-usuarios que el comprador sea un cliente activo. */
@Component
public class UsuariosCliente extends ClienteServicio {

    public UsuariosCliente(RestClient.Builder builder, JwtService jwtService,
                           @Value("${petsalud.servicios.usuarios-url:http://localhost:8081}") String url) {
        super(builder, url, jwtService, "ms-usuarios");
    }

    @Override
    protected String origen() {
        return "ms-comercial";
    }

    public UsuarioResumen usuario(Long id) {
        return get("/api/internal/usuarios/{id}", UsuarioResumen.class, id);
    }
}
