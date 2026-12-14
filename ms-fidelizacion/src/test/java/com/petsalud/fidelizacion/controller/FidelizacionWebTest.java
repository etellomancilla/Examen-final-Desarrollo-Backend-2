package com.petsalud.fidelizacion.controller;

import com.petsalud.common.pruebas.ComoUsuario;
import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import com.petsalud.fidelizacion.dto.SaldoPuntos;
import com.petsalud.fidelizacion.entity.*;
import com.petsalud.fidelizacion.hateoas.FidelizacionAssembler;
import com.petsalud.fidelizacion.security.SecurityConfig;
import com.petsalud.fidelizacion.service.NotificacionService;
import com.petsalud.fidelizacion.service.RecompensaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {RecompensaController.class, NotificacionController.class, InternoController.class})
@Import({SecurityConfig.class, JwtService.class, RespuestasSeguridadJson.class, FidelizacionAssembler.class})
@DisplayName("ms-fidelizacion: seguridad por rol, dueño de los datos y enlaces HATEOAS")
class FidelizacionWebTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;
    @MockBean private RecompensaService recompensas;
    @MockBean private NotificacionService notificaciones;

    private Recompensa compra() {
        return Recompensa.builder().id(3L).usuarioId(5L).puntos(31).tipo(TipoMovimiento.ACUMULACION)
                .origen(OrigenPuntos.COMPRA).referencia("venta-12").build();
    }

    @Nested
    @DisplayName("/api/recompensas")
    class Recompensas {
        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE ve su saldo con la acción canjear y sus movimientos con enlace a la venta que los originó")
        void clientePropio() throws Exception {
            when(recompensas.saldo(5L)).thenReturn(new SaldoPuntos(5L, 131, 0, 131));
            when(recompensas.movimientos(5L)).thenReturn(List.of(compra()));
            mvc.perform(get("/api/recompensas/usuario/5/saldo")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.saldo").value(131))
                    .andExpect(jsonPath("$._links.canjear.href").value("http://localhost/api/recompensas/usuario/5/canje"));
            mvc.perform(get("/api/recompensas/usuario/5")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.recompensas[0]._links.venta.href").value("http://localhost/api/ventas/12"))
                    .andExpect(jsonPath("$._links.saldo").exists());
        }

        @Test
        @ComoUsuario(id = 6, rol = "CLIENTE")
        @DisplayName("CLIENTE no ve ni canjea los puntos de otro cliente -> 403; tampoco lista todo ni bonifica")
        void clienteAjeno() throws Exception {
            mvc.perform(get("/api/recompensas/usuario/5/saldo")).andExpect(status().isForbidden());
            mvc.perform(post("/api/recompensas/usuario/5/canje").contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":10}"))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/recompensas")).andExpect(status().isForbidden());
            mvc.perform(post("/api/recompensas/usuario/6/bonificacion").contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":10}"))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(recompensas);
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("Canje propio -> 201; saldo insuficiente -> 409; sin saldo no se ofrece canjear")
        void canje() throws Exception {
            when(recompensas.canjear(5L, 100, "Descuento")).thenReturn(Recompensa.builder().id(9L).usuarioId(5L).puntos(100)
                    .tipo(TipoMovimiento.CANJE).origen(OrigenPuntos.CANJE).build());
            when(recompensas.canjear(5L, 999, null)).thenThrow(new IllegalStateException("Saldo insuficiente"));
            when(recompensas.saldo(5L)).thenReturn(new SaldoPuntos(5L, 100, 100, 0));
            mvc.perform(post("/api/recompensas/usuario/5/canje").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"puntos\":100,\"descripcion\":\"Descuento\"}"))
                    .andExpect(status().isCreated()).andExpect(header().string("Location", endsWith("/api/recompensas/9")))
                    .andExpect(jsonPath("$.tipo").value("CANJE")).andExpect(jsonPath("$._links.venta").doesNotExist());
            mvc.perform(post("/api/recompensas/usuario/5/canje").contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":999}"))
                    .andExpect(status().isConflict());
            mvc.perform(get("/api/recompensas/usuario/5/saldo")).andExpect(jsonPath("$._links.canjear").doesNotExist());
        }

        @Test
        @ComoUsuario(id = 2, rol = "VETERINARIO")
        @DisplayName("VETERINARIO consulta saldos pero no canjea ni bonifica")
        void veterinario() throws Exception {
            when(recompensas.saldo(5L)).thenReturn(new SaldoPuntos(5L, 100, 0, 100));
            mvc.perform(get("/api/recompensas/usuario/5/saldo")).andExpect(status().isOk()).andExpect(jsonPath("$._links.canjear").doesNotExist());
            mvc.perform(post("/api/recompensas/usuario/5/canje").contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":1}")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN lista todo, ve un movimiento de un servicio (enlace a la cita) y bonifica -> 201")
        void admin() throws Exception {
            Recompensa servicio = Recompensa.builder().id(4L).usuarioId(5L).puntos(50).tipo(TipoMovimiento.ACUMULACION)
                    .origen(OrigenPuntos.SERVICIO).referencia("cita-7").build();
            when(recompensas.todos()).thenReturn(List.of(compra()));
            when(recompensas.obtener(4L)).thenReturn(servicio);
            when(recompensas.bonificar(5L, 200, "Cumpleaños")).thenReturn(Recompensa.builder().id(10L).usuarioId(5L).puntos(200).build());
            mvc.perform(get("/api/recompensas")).andExpect(status().isOk());
            mvc.perform(get("/api/recompensas/4")).andExpect(jsonPath("$._links.cita.href").value("http://localhost/api/citas/7"));
            mvc.perform(post("/api/recompensas/usuario/5/bonificacion").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"puntos\":200,\"descripcion\":\"Cumpleaños\"}")).andExpect(status().isCreated());
        }
    }

    @Nested
    @DisplayName("/api/notificaciones")
    class Notificaciones {
        private Notificacion pendiente() {
            return Notificacion.builder().id(1L).usuarioId(5L).tipo(TipoNotificacion.RECORDATORIO_SALUD).titulo("Vacuna").build();
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE ve sus notificaciones con 'marcar-leida' y las marca; no envía ni lanza campañas")
        void cliente() throws Exception {
            Notificacion leida = pendiente();
            leida.setLeida(true);
            when(notificaciones.deUsuario(5L, true)).thenReturn(List.of(pendiente()));
            when(notificaciones.marcarLeida(1L)).thenReturn(leida);
            when(notificaciones.obtener(1L)).thenReturn(pendiente());
            mvc.perform(get("/api/notificaciones/usuario/5").param("noLeidas", "true")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.notificaciones[0]._links.marcar-leida").exists());
            mvc.perform(get("/api/notificaciones/1")).andExpect(status().isOk());
            mvc.perform(put("/api/notificaciones/1/leida")).andExpect(status().isOk()).andExpect(jsonPath("$._links.marcar-leida").doesNotExist());
            mvc.perform(post("/api/notificaciones/usuario/6").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mvc.perform(post("/api/notificaciones/campanias").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
        @DisplayName("RECEPCIONISTA envía un recordatorio -> 201; no elimina ni lanza campañas")
        void recepcion() throws Exception {
            when(notificaciones.enviar(eq(5L), eq(TipoNotificacion.RECORDATORIO_CITA), eq("Cita mañana"), any())).thenReturn(pendiente());
            mvc.perform(post("/api/notificaciones/usuario/5").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"tipo\":\"RECORDATORIO_CITA\",\"titulo\":\"Cita mañana\"}")).andExpect(status().isCreated());
            mvc.perform(delete("/api/notificaciones/1")).andExpect(status().isForbidden());
            mvc.perform(get("/api/notificaciones/campanias")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN lanza una campaña de adopción -> 201 con destinatarios y la lista; elimina -> 204")
        void admin() throws Exception {
            Campania c = Campania.builder().id(2L).tipo(TipoNotificacion.CAMPANIA_ADOPCION).titulo("Adopta").destinatarios(1).build();
            when(notificaciones.crearCampania(TipoNotificacion.CAMPANIA_ADOPCION, "Adopta", "Sábado")).thenReturn(c);
            when(notificaciones.campanias()).thenReturn(List.of(c));
            mvc.perform(post("/api/notificaciones/campanias").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tipo\":\"CAMPANIA_ADOPCION\",\"titulo\":\"Adopta\",\"mensaje\":\"Sábado\"}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.destinatarios").value(1))
                    .andExpect(header().string("Location", endsWith("/api/notificaciones/campanias/2")));
            mvc.perform(get("/api/notificaciones/campanias")).andExpect(jsonPath("$._embedded.campanias[0].titulo").value("Adopta"));
            mvc.perform(delete("/api/notificaciones/1")).andExpect(status().isNoContent());
        }
    }

    @Nested
    @DisplayName("Internos")
    class Internos {
        @Test
        @DisplayName("Con token de servicio acredita puntos y notifica; con token de usuario -> 403")
        void internos() throws Exception {
            when(recompensas.acumular(5L, 31, OrigenPuntos.COMPRA, "Compra", "venta-12")).thenReturn(compra());
            when(notificaciones.enviar(5L, TipoNotificacion.RECORDATORIO_SALUD, "Vacuna", "m")).thenReturn(
                    Notificacion.builder().id(1L).usuarioId(5L).build());
            String servicio = "Bearer " + jwt.generarTokenServicio("ms-comercial");
            mvc.perform(post("/api/internal/puntos").header("Authorization", servicio).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"usuarioId\":5,\"puntos\":31,\"origen\":\"COMPRA\",\"descripcion\":\"Compra\",\"referencia\":\"venta-12\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.puntos").value(31));
            mvc.perform(post("/api/internal/notificaciones").header("Authorization", servicio).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"usuarioId\":5,\"tipo\":\"RECORDATORIO_SALUD\",\"titulo\":\"Vacuna\",\"mensaje\":\"m\"}"))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/internal/puntos").header("Authorization", "Bearer " + jwt.generarToken(1L, "a@p.cl", "ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mvc.perform(post("/api/internal/puntos").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":5}"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
