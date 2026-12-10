package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.service.CitaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CitaController.class)
@DisplayName("Seguridad /api/citas")
class CitaControllerSecurityTest extends SeguridadWebTestBase {

    @MockBean private CitaService citaService;

    private final String fecha = LocalDateTime.now().plusDays(3).withNano(0).toString();

    private Cita cita() {
        return DatosPrueba.cita(1L, DatosPrueba.mascota(1L, DatosPrueba.cliente()), DatosPrueba.veterinario());
    }

    private MockHttpServletRequestBuilder agendar() {
        return post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                .content("{\"mascotaId\":1,\"veterinarioId\":10,\"fechaHora\":\"" + fecha + "\",\"motivo\":\"Vacuna\"}");
    }

    @Test
    @DisplayName("Sin autenticación -> 401")
    void anonimo() throws Exception {
        mockMvc.perform(agendar()).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/citas/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(citaService);
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE agenda una cita -> 201 con Location y enlaces HATEOAS (POST sin token CSRF)")
    void clienteAgenda() throws Exception {
        when(citaService.agendarCita(eq(1L), eq(10L), any(LocalDateTime.class), eq("Vacuna"))).thenReturn(cita());
        mockMvc.perform(agendar())
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/citas/1"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas/1"))
                .andExpect(jsonPath("$.estado").value("AGENDADA"))
                .andExpect(jsonPath("$.veterinario.password").doesNotExist());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO no agenda citas a nombre de clientes -> 403")
    void veterinarioNoAgenda() throws Exception {
        mockMvc.perform(agendar()).andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE no puede marcar una cita como Completada -> 403")
    void clienteNoCambiaEstado() throws Exception {
        mockMvc.perform(put("/api/citas/1/estado").param("estado", "Completada")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO cambia el estado -> 200")
    void veterinarioCambiaEstado() throws Exception {
        Cita completada = cita();
        completada.completar();
        when(citaService.actualizarEstadoCita(1L, "Completada")).thenReturn(completada);

        mockMvc.perform(put("/api/citas/1/estado").param("estado", "Completada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("Estado inválido -> 400; transición no permitida -> 409")
    void erroresDeEstado() throws Exception {
        when(citaService.actualizarEstadoCita(1L, "xyz")).thenThrow(new IllegalArgumentException("Estado de cita inválido"));
        when(citaService.actualizarEstadoCita(1L, "Agendada")).thenThrow(new IllegalStateException("No se puede cambiar"));

        mockMvc.perform(put("/api/citas/1/estado").param("estado", "xyz")).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/citas/1/estado").param("estado", "Agendada")).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE no ve la agenda de un veterinario ni el rango de fechas -> 403")
    void clienteNoVeAgenda() throws Exception {
        mockMvc.perform(get("/api/citas/veterinario/10")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/citas/entre-fechas").param("inicio", fecha).param("fin", fecha))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO consulta su agenda y el rango de fechas -> 200")
    void veterinarioVeAgenda() throws Exception {
        when(citaService.listarCitasPorVeterinario(10L)).thenReturn(List.of(cita()));
        when(citaService.listarCitasEntreFechas(any(), any())).thenReturn(List.of(cita()));

        mockMvc.perform(get("/api/citas/veterinario/10")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.citas.length()").value(1));
        mockMvc.perform(get("/api/citas/entre-fechas").param("inicio", fecha).param("fin", fecha)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE consulta citas de su mascota, por id, y cancela -> 200; inexistente -> 404")
    void clienteConsultaYCancela() throws Exception {
        Cita cancelada = cita();
        cancelada.cancelar();
        when(citaService.listarCitasPorMascota(1L)).thenReturn(List.of(cita()));
        when(citaService.obtenerCitaPorId(1L)).thenReturn(Optional.of(cita()));
        when(citaService.obtenerCitaPorId(99L)).thenReturn(Optional.empty());
        when(citaService.cancelarCita(1L)).thenReturn(cancelada);

        mockMvc.perform(get("/api/citas/mascota/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/citas/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/citas/99")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/citas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value(EstadoCita.CANCELADA.name()));
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("Conflicto de horario del veterinario -> 409; fecha mal formada -> 400")
    void erroresAlAgendar() throws Exception {
        when(citaService.agendarCita(anyLong(), anyLong(), any(), anyString()))
                .thenThrow(new IllegalStateException("El veterinario ya tiene una cita agendada en ese horario"));

        mockMvc.perform(agendar())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El veterinario ya tiene una cita agendada en ese horario"));
        mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mascotaId\":1,\"veterinarioId\":10,\"fechaHora\":\"mañana\",\"motivo\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }
}
