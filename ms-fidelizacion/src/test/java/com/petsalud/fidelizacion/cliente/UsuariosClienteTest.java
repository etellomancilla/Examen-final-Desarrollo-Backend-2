package com.petsalud.fidelizacion.cliente;

import com.petsalud.common.seguridad.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("UsuariosCliente - consultas a ms-usuarios")
class UsuariosClienteTest {

    @Test
    @DisplayName("Obtiene un usuario y la lista de clientes que aceptan promociones")
    void consultas() {
        RestClient.Builder b = RestClient.builder();
        MockRestServiceServer s = MockRestServiceServer.bindTo(b).build();
        UsuariosCliente c = new UsuariosCliente(b, new JwtService("clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop", 60), "http://usuarios");
        s.expect(requestTo("http://usuarios/api/internal/usuarios/5"))
                .andRespond(withSuccess("{\"id\":5,\"rol\":\"CLIENTE\",\"activo\":true,\"recibirPromociones\":true}", MediaType.APPLICATION_JSON));
        s.expect(requestTo("http://usuarios/api/internal/usuarios?promociones=true"))
                .andRespond(withSuccess("[{\"id\":5},{\"id\":7}]", MediaType.APPLICATION_JSON));
        assertThat(c.obtener(5L).activo()).isTrue();
        assertThat(c.clientes(true)).hasSize(2);
        s.verify();
    }
}
