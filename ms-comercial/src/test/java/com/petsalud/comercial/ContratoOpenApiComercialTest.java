package com.petsalud.comercial;

import com.petsalud.common.pruebas.ContratoOpenApiBase;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Contrato OpenAPI de ms-comercial")
class ContratoOpenApiComercialTest extends ContratoOpenApiBase {
    @Override
    protected String servicio() {
        return "ms-comercial";
    }

    @Override
    protected List<String> operacionesRequeridas() {
        return List.of("POST /api/ventas", "GET /api/inventario/alertas", "GET /api/inventario/producto/{productoId}",
                "PUT /api/pedidos/{id}/recepcion", "GET /api/reportes/productos-mas-vendidos", "GET /api/reportes/ventas-por-mes");
    }

    @Override
    protected Set<String> operacionesPublicas() {
        return Set.of("GET /api/productos", "GET /api/productos/{id}", "GET /api/sucursales", "GET /api/sucursales/{id}");
    }
}
