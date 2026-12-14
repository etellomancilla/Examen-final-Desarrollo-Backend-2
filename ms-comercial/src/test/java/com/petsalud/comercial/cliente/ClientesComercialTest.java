package com.petsalud.comercial.cliente;

import com.petsalud.common.seguridad.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("Clientes REST de ms-comercial")
class ClientesComercialTest {

    private final JwtService jwt = new JwtService("clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop", 60);

    @Test
    @DisplayName("Valida el cliente en ms-usuarios y acredita puntos de compra con referencia venta-N")
    void clientes() {
        RestClient.Builder b = RestClient.builder();
        MockRestServiceServer s = MockRestServiceServer.bindTo(b).build();
        s.expect(requestTo("http://usuarios/api/internal/usuarios/5"))
                .andRespond(withSuccess("{\"id\":5,\"rol\":\"CLIENTE\",\"activo\":true}", MediaType.APPLICATION_JSON));
        assertThat(new UsuariosCliente(b, jwt, "http://usuarios").usuario(5L).rol()).isEqualTo("CLIENTE");
        s.verify();

        RestClient.Builder b2 = RestClient.builder();
        MockRestServiceServer s2 = MockRestServiceServer.bindTo(b2).build();
        s2.expect(requestTo("http://fide/api/internal/puntos")).andExpect(jsonPath("$.origen").value("COMPRA"))
                .andExpect(jsonPath("$.referencia").value("venta-12")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        new FidelizacionCliente(b2, jwt, "http://fide").acreditarPuntos(5L, 31, "Compra", "venta-12");
        s2.verify();
    }
}
