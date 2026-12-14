package com.petsalud.clinica.cliente;

import com.petsalud.common.seguridad.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("Clientes REST de ms-clinica hacia ms-usuarios y ms-fidelizacion")
class ClientesClinicaTest {

    private final JwtService jwt = new JwtService("clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop", 60);

    @Test
    @DisplayName("Consulta mascota y veterinario con token de servicio")
    void usuarios() {
        RestClient.Builder b = RestClient.builder();
        MockRestServiceServer s = MockRestServiceServer.bindTo(b).build();
        UsuariosCliente c = new UsuariosCliente(b, jwt, "http://usuarios");
        s.expect(requestTo("http://usuarios/api/internal/mascotas/1")).andExpect(header("Authorization", startsWith("Bearer ")))
                .andRespond(withSuccess("{\"id\":1,\"nombre\":\"Firulais\",\"propietarioId\":5}", MediaType.APPLICATION_JSON));
        s.expect(requestTo("http://usuarios/api/internal/usuarios/2"))
                .andRespond(withSuccess("{\"id\":2,\"rol\":\"VETERINARIO\",\"activo\":true}", MediaType.APPLICATION_JSON));
        assertThat(c.mascota(1L).propietarioId()).isEqualTo(5L);
        assertThat(c.usuario(2L).rol()).isEqualTo("VETERINARIO");
        s.verify();
    }

    @Test
    @DisplayName("Acredita puntos por servicio con su referencia y envía recordatorios")
    void fidelizacion() {
        RestClient.Builder b = RestClient.builder();
        MockRestServiceServer s = MockRestServiceServer.bindTo(b).build();
        FidelizacionCliente c = new FidelizacionCliente(b, jwt, "http://fide");
        s.expect(requestTo("http://fide/api/internal/puntos")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.origen").value("SERVICIO")).andExpect(jsonPath("$.referencia").value("cita-1"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        s.expect(requestTo("http://fide/api/internal/notificaciones")).andExpect(jsonPath("$.tipo").value("RECORDATORIO_CITA"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        c.acreditarPuntos(5L, 50, "Consulta", "cita-1");
        c.notificar(5L, "RECORDATORIO_CITA", "Cita", "Mañana 10:00");
        s.verify();
    }
}
