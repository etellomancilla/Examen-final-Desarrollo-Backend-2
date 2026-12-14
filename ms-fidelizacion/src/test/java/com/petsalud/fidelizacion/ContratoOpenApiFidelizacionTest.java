package com.petsalud.fidelizacion;

import com.petsalud.common.pruebas.ContratoOpenApiBase;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Contrato OpenAPI de ms-fidelizacion")
class ContratoOpenApiFidelizacionTest extends ContratoOpenApiBase {
    @Override
    protected String servicio() {
        return "ms-fidelizacion";
    }

    @Override
    protected List<String> operacionesRequeridas() {
        return List.of("GET /api/recompensas", "GET /api/recompensas/usuario/{usuarioId}/saldo", "POST /api/recompensas/usuario/{usuarioId}/canje",
                "GET /api/notificaciones/usuario/{usuarioId}", "POST /api/notificaciones/campanias");
    }

    @Override
    protected Set<String> operacionesPublicas() {
        return Set.of();
    }
}
