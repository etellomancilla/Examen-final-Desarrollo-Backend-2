package com.petsalud.clinica;

import com.petsalud.common.pruebas.ContratoOpenApiBase;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Contrato OpenAPI de ms-clinica")
class ContratoOpenApiClinicaTest extends ContratoOpenApiBase {
    @Override
    protected String servicio() {
        return "ms-clinica";
    }

    @Override
    protected List<String> operacionesRequeridas() {
        return List.of("POST /api/citas", "GET /api/veterinarios/{veterinarioId}/disponibilidad", "PUT /api/citas/{id}/estado",
                "GET /api/expedientes/mascota/{mascotaId}", "POST /api/expedientes", "GET /api/auditoria/expedientes",
                "POST /api/recordatorios/ejecutar", "GET /api/reportes/servicios-mas-solicitados");
    }

    @Override
    protected Set<String> operacionesPublicas() {
        return Set.of();
    }
}
