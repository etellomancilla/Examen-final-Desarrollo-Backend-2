package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.TipoMovimientoPuntos;
import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.RecompensaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Enlaces HATEOAS en las respuestas reales de la API y seguridad de los endpoints nuevos. */
@WebMvcTest(controllers = {CitaController.class, RecompensaController.class, ApiRootController.class,
        MascotaController.class, ExpedienteMedicoController.class})
@DisplayName("HATEOAS en las respuestas de la API")
class HateoasEndpointsTest extends SeguridadWebTestBase {

    @MockBean private CitaService citaService;
    @MockBean private RecompensaService recompensaService;
    @MockBean private MascotaService mascotaService;
    @MockBean private ExpedienteMedicoService expedienteService;

    private Cita cita() {
        return DatosPrueba.cita(15L, DatosPrueba.mascota(1L, DatosPrueba.cliente()), DatosPrueba.veterinario());
    }

    @Nested
    @DisplayName("Cita")
    class Citas {

        @Test
        @WithMockUser(authorities = "VETERINARIO")
        @DisplayName("GET /api/citas/{id} responde HAL con enlaces a mascota, expediente, agenda y acciones")
        void citaComoVeterinario() throws Exception {
            when(citaService.obtenerCitaPorId(15L)).thenReturn(Optional.of(cita()));

            mockMvc.perform(get("/api/citas/15"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                    .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas/15"))
                    .andExpect(jsonPath("$._links.mascota.href").value("http://localhost/api/mascotas/1"))
                    .andExpect(jsonPath("$._links.expediente-mascota.href").value("http://localhost/api/expedientes/mascota/1"))
                    .andExpect(jsonPath("$._links.agenda-veterinario.href").value("http://localhost/api/citas/veterinario/10"))
                    .andExpect(jsonPath("$._links.completar.href").value("http://localhost/api/citas/15/estado?estado=COMPLETADA"))
                    .andExpect(jsonPath("$._links.cancelar.href").value("http://localhost/api/citas/15"))
                    .andExpect(jsonPath("$._links.citas.href").value("http://localhost/api/citas"));
        }

        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("El mismo recurso visto por un CLIENTE no incluye enlaces que le darían 403")
        void citaComoCliente() throws Exception {
            when(citaService.obtenerCitaPorId(15L)).thenReturn(Optional.of(cita()));

            mockMvc.perform(get("/api/citas/15"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.self").exists())
                    .andExpect(jsonPath("$._links.cancelar").exists())
                    .andExpect(jsonPath("$._links.expediente-mascota").doesNotExist())
                    .andExpect(jsonPath("$._links.completar").doesNotExist())
                    .andExpect(jsonPath("$._links.citas").doesNotExist());
        }

        @Test
        @WithMockUser(authorities = "VETERINARIO")
        @DisplayName("GET /api/citas: colección HAL con _embedded.citas, enlaces por ítem y self de la colección")
        void coleccionCitas() throws Exception {
            when(citaService.listarTodas()).thenReturn(List.of(cita()));

            mockMvc.perform(get("/api/citas"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.citas.length()").value(1))
                    .andExpect(jsonPath("$._embedded.citas[0]._links.self.href").value("http://localhost/api/citas/15"))
                    .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas"));
        }

        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("GET /api/citas (todas) está reservado al personal clínico -> 403 para CLIENTE")
        void coleccionCitasCliente() throws Exception {
            mockMvc.perform(get("/api/citas")).andExpect(status().isForbidden());
            verifyNoInteractions(citaService);
        }

        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("Cuerpo JSON mal formado, campos obligatorios faltantes o id no numérico -> 400")
        void erroresDeEntrada() throws Exception {
            mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").value("mascotaId y veterinarioId son obligatorios"));
            mockMvc.perform(get("/api/citas/abc")).andExpect(status().isBadRequest());
            verifyNoInteractions(citaService);
        }
    }

    @Nested
    @DisplayName("Punto de entrada GET /api")
    class PuntoDeEntrada {

        @Test
        @DisplayName("Sin sesión: solo login, registro y documentación")
        void anonimo() throws Exception {
            mockMvc.perform(get("/api"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.self.href").value("http://localhost/api"))
                    .andExpect(jsonPath("$._links.login.href").value("http://localhost/api/auth/login"))
                    .andExpect(jsonPath("$._links.registro.href").value("http://localhost/api/usuarios/registro"))
                    .andExpect(jsonPath("$._links.swagger-ui.href").value("http://localhost/swagger-ui.html"))
                    .andExpect(jsonPath("$._links.documentacion-openapi.href").value("http://localhost/v3/api-docs"))
                    .andExpect(jsonPath("$._links.citas").doesNotExist())
                    .andExpect(jsonPath("$._links.productos").doesNotExist());
        }

        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("CLIENTE: catálogo y agendar cita, pero no las colecciones del personal")
        void cliente() throws Exception {
            mockMvc.perform(get("/api"))
                    .andExpect(jsonPath("$._links.productos").exists())
                    .andExpect(jsonPath("$._links.agendar-cita").exists())
                    .andExpect(jsonPath("$._links.expedientes").doesNotExist())
                    .andExpect(jsonPath("$._links.ventas").doesNotExist());
        }

        @Test
        @WithMockUser(authorities = "ADMIN")
        @DisplayName("ADMIN: todas las colecciones")
        void admin() throws Exception {
            mockMvc.perform(get("/api"))
                    .andExpect(jsonPath("$._links.citas.href").value("http://localhost/api/citas"))
                    .andExpect(jsonPath("$._links.expedientes").exists())
                    .andExpect(jsonPath("$._links.mascotas").exists())
                    .andExpect(jsonPath("$._links.ventas").exists())
                    .andExpect(jsonPath("$._links.recompensas").exists())
                    .andExpect(jsonPath("$._links.usuarios").exists());
        }
    }

    @Nested
    @DisplayName("Recompensas: saldo y canje")
    class Recompensas {

        @Test
        @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
        @DisplayName("CLIENTE consulta su saldo: 200 con la acción canjear")
        void saldoPropio() throws Exception {
            when(recompensaService.consultarSaldo(1L)).thenReturn(new SaldoPuntos(1L, 300, 100, 200));

            mockMvc.perform(get("/api/recompensas/usuario/1/saldo"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.saldo").value(200))
                    .andExpect(jsonPath("$._links.canjear.href").value("http://localhost/api/recompensas/usuario/1/canje"))
                    .andExpect(jsonPath("$._links.movimientos.href").value("http://localhost/api/recompensas/usuario/1"));
        }

        @Test
        @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
        @DisplayName("CLIENTE canjea sus puntos -> 201; puntos de otro cliente -> 403; saldo insuficiente -> 409")
        void canje() throws Exception {
            when(recompensaService.canjearPuntos(eq(1L), eq(100), eq("Descuento")))
                    .thenReturn(Recompensa.builder().id(30L).puntos(100).tipo(TipoMovimientoPuntos.CANJE)
                            .usuario(DatosPrueba.cliente()).build());
            when(recompensaService.canjearPuntos(eq(1L), eq(999), isNull()))
                    .thenThrow(new IllegalStateException("Saldo insuficiente"));

            mockMvc.perform(post("/api/recompensas/usuario/1/canje").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"puntos\":100,\"descripcion\":\"Descuento\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/recompensas/30")))
                    .andExpect(jsonPath("$.tipo").value("CANJE"))
                    .andExpect(jsonPath("$._links.saldo.href").value("http://localhost/api/recompensas/usuario/1/saldo"));
            mockMvc.perform(post("/api/recompensas/usuario/2/canje").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"puntos\":10}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/recompensas/usuario/1/canje").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"puntos\":999}"))
                    .andExpect(status().isConflict());
        }

        @Test
        @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
        @DisplayName("Canje sin cantidad de puntos -> se envía 0 al servicio, que responde 400")
        void canjeSinPuntos() throws Exception {
            when(recompensaService.canjearPuntos(eq(1L), eq(0), isNull()))
                    .thenThrow(new IllegalArgumentException("Los puntos a canjear deben ser mayores a 0"));
            mockMvc.perform(post("/api/recompensas/usuario/1/canje").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser(authorities = "VETERINARIO")
        @DisplayName("VETERINARIO no canjea puntos ni ve todas las recompensas -> 403")
        void veterinario() throws Exception {
            mockMvc.perform(post("/api/recompensas/usuario/1/canje").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"puntos\":10}")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/recompensas")).andExpect(status().isForbidden());
            verify(recompensaService, never()).canjearPuntos(anyLong(), anyInt(), any());
        }

        @Test
        @WithMockUser(authorities = "ADMIN")
        @DisplayName("ADMIN lista todos los movimientos y los de un cliente con enlace al saldo")
        void admin() throws Exception {
            Recompensa r = Recompensa.builder().id(12L).puntos(50).usuario(DatosPrueba.cliente()).build();
            when(recompensaService.listarTodas()).thenReturn(List.of(r));
            when(recompensaService.listarRecompensasPorUsuario(1L)).thenReturn(List.of(r));
            when(recompensaService.obtenerRecompensaPorId(12L)).thenReturn(Optional.of(r));

            mockMvc.perform(get("/api/recompensas"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.recompensas[0].puntos").value(50));
            mockMvc.perform(get("/api/recompensas/usuario/1"))
                    .andExpect(jsonPath("$._links.saldo.href").value("http://localhost/api/recompensas/usuario/1/saldo"));
            mockMvc.perform(get("/api/recompensas/12"))
                    .andExpect(jsonPath("$._links.movimientos-usuario").exists());
        }
    }

    @Nested
    @DisplayName("Listados generales nuevos")
    class Listados {

        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("CLIENTE no lista todas las mascotas ni todos los expedientes -> 403")
        void cliente() throws Exception {
            mockMvc.perform(get("/api/mascotas")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/expedientes")).andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(authorities = "VETERINARIO")
        @DisplayName("VETERINARIO lista mascotas y expedientes con enlaces HATEOAS")
        void veterinario() throws Exception {
            when(mascotaService.listarTodas()).thenReturn(List.of(DatosPrueba.mascota(1L, DatosPrueba.cliente())));
            when(expedienteService.listarTodos()).thenReturn(List.of(DatosPrueba.expedienteCompleto()));

            mockMvc.perform(get("/api/mascotas"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.mascotas[0]._links.expediente.href")
                            .value("http://localhost/api/expedientes/mascota/1"));
            mockMvc.perform(get("/api/expedientes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.expedientes[0]._links.self.href").value("http://localhost/api/expedientes/8"));
        }
    }
}
