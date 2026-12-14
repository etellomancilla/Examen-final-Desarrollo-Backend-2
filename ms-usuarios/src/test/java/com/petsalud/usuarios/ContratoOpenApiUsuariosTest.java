package com.petsalud.usuarios;

import com.petsalud.common.pruebas.ContratoOpenApiBase;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Contrato OpenAPI de ms-usuarios")
class ContratoOpenApiUsuariosTest extends ContratoOpenApiBase {

    @Override
    protected String servicio() {
        return "ms-usuarios";
    }

    @Override
    protected List<String> operacionesRequeridas() {
        return List.of("POST /api/auth/login", "POST /api/usuarios/registro", "GET /api/mascotas", "GET /api/mascotas/{id}",
                "POST /api/mascotas/propietario/{propietarioId}", "GET /api/privacidad/mis-datos", "DELETE /api/privacidad/mi-cuenta", "GET /api");
    }

    @Override
    protected Set<String> operacionesPublicas() {
        return Set.of("POST /api/auth/login", "POST /api/usuarios/registro", "GET /api");
    }
}
