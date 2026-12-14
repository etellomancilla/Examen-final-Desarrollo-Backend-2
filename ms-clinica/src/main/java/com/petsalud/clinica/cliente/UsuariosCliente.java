package com.petsalud.clinica.cliente;

import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.common.integracion.ClienteServicio;
import com.petsalud.common.seguridad.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Consulta a ms-usuarios la mascota (y su dueño) y el veterinario de cada cita. */
@Component
public class UsuariosCliente extends ClienteServicio {

    public UsuariosCliente(RestClient.Builder builder, JwtService jwtService,
                           @Value("${petsalud.servicios.usuarios-url:http://localhost:8081}") String url) {
        super(builder, url, jwtService, "ms-usuarios");
    }

    @Override
    protected String origen() {
        return "ms-clinica";
    }

    public MascotaResumen mascota(Long id) {
        return get("/api/internal/mascotas/{id}", MascotaResumen.class, id);
    }

    public UsuarioResumen usuario(Long id) {
        return get("/api/internal/usuarios/{id}", UsuarioResumen.class, id);
    }
}
