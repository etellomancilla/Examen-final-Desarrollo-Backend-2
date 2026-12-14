package com.petsalud.common.integracion;

import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.common.web.ServicioNoDisponibleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@DisplayName("ClienteServicio - comunicación REST entre microservicios")
class ClienteServicioTest {

    private final JwtService jwt = new JwtService("clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop", 60);
    private MockRestServiceServer servidor;
    private ClientePrueba cliente;

    static class ClientePrueba extends ClienteServicio {
        ClientePrueba(RestClient.Builder b, JwtService jwt) {
            super(b, "http://ms-destino", jwt, "ms-destino");
        }

        @Override
        protected String origen() {
            return "ms-origen";
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> uno(long id) {
            return get("/api/internal/cosas/{id}", Map.class, id);
        }

        List<Map<String, Object>> lista() {
            return get("/api/internal/cosas", new ParameterizedTypeReference<>() { });
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> crear(Object cuerpo) {
            return post("/api/internal/cosas", cuerpo, Map.class);
        }
    }

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new ClientePrueba(builder, jwt);
    }

    @Test
    @DisplayName("GET y POST viajan con un token de servicio válido (rol SERVICIO)")
    void llamadasConToken() {
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas/7")).andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Bearer ")))
                .andRespond(withSuccess("{\"id\":7}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"id\":1},{\"id\":2}]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.nombre").value("x"))
                .andRespond(withSuccess("{\"ok\":true}", MediaType.APPLICATION_JSON));

        assertThat(cliente.uno(7)).containsEntry("id", 7);
        assertThat(cliente.lista()).hasSize(2);
        assertThat(cliente.crear(Map.of("nombre", "x"))).containsEntry("ok", true);
        servidor.verify();
    }

    @Test
    @DisplayName("404 -> RecursoNoEncontradoException con el mensaje del servicio destino")
    void noEncontrado() {
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas/9"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":404,\"mensaje\":\"Mascota no encontrada\"}"));
        assertThatThrownBy(() -> cliente.uno(9)).isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Mascota no encontrada");
    }

    @Test
    @DisplayName("400 -> IllegalArgumentException; 409 -> IllegalStateException; sin mensaje usa uno por defecto")
    void erroresDeNegocio() {
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas")).andRespond(withBadRequest().body("{\"mensaje\":\"dato malo\"}"));
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas")).andRespond(withStatus(HttpStatus.CONFLICT).body("sin json"));
        assertThatThrownBy(() -> cliente.crear(Map.of())).isInstanceOf(IllegalArgumentException.class).hasMessage("dato malo");
        assertThatThrownBy(() -> cliente.crear(Map.of())).isInstanceOf(IllegalStateException.class).hasMessage("Conflicto en ms-destino");
    }

    @Test
    @DisplayName("5xx o servicio caído -> ServicioNoDisponibleException (503)")
    void servicioCaido() {
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas/1")).andRespond(withServerError());
        servidor.expect(requestTo("http://ms-destino/api/internal/cosas")).andRespond(request -> { throw new IOException("conexión rechazada"); });
        assertThatThrownBy(() -> cliente.uno(1)).isInstanceOf(ServicioNoDisponibleException.class).hasMessageContaining("respondió con error");
        assertThatThrownBy(() -> cliente.lista()).isInstanceOf(ServicioNoDisponibleException.class).hasMessageContaining("no responde");
    }
}
