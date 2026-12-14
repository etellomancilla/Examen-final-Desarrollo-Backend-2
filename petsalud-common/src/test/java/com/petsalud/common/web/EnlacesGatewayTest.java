package com.petsalud.common.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("EnlacesGateway - enlaces a recursos de otros microservicios")
class EnlacesGatewayTest {

    @AfterEach
    void limpiar() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("Usa el host de la petición actual (el gateway) y la ruta indicada")
    void enlace() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/mascotas/1");
        req.setServerName("localhost");
        req.setServerPort(8080);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        var link = EnlacesGateway.enlace("/api/citas/mascota/1", "citas");
        assertThat(link.getHref()).isEqualTo("http://localhost:8080/api/citas/mascota/1");
        assertThat(link.getRel().value()).isEqualTo("citas");
    }
}
