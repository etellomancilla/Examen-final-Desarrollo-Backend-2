package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ExpedienteMedicoController.class)
@DisplayName("Seguridad /api/expedientes (datos clínicos sensibles)")
class ExpedienteMedicoControllerSecurityTest extends SeguridadWebTestBase {

    @MockBean private ExpedienteMedicoService expedienteService;

    @Test
    @DisplayName("Sin autenticación -> 401")
    void anonimo() throws Exception {
        mockMvc.perform(get("/api/expedientes/mascota/1")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE no accede a expedientes médicos (lectura ni escritura) -> 403")
    void clienteBloqueado() throws Exception {
        mockMvc.perform(get("/api/expedientes/mascota/1")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/expedientes/1")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/expedientes")
                .contentType(MediaType.APPLICATION_JSON).content("{\"mascotaId\":1,\"veterinarioId\":10}")).andExpect(status().isForbidden());
        verifyNoInteractions(expedienteService);
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO consulta el historial en tiempo real -> 200; inexistente -> 404")
    void veterinarioConsulta() throws Exception {
        when(expedienteService.listarRegistrosPorMascota(1L)).thenReturn(List.of(DatosPrueba.expedienteCompleto()));
        when(expedienteService.obtenerRegistroPorId(1L)).thenReturn(Optional.of(DatosPrueba.expedienteCompleto()));
        when(expedienteService.obtenerRegistroPorId(2L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/expedientes/mascota/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes[0].diagnostico").value("Gastroenteritis"));
        mockMvc.perform(get("/api/expedientes/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/expedientes/2")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO registra un diagnóstico -> 201; registro incompleto -> 400")
    void veterinarioRegistra() throws Exception {
        when(expedienteService.agregarRegistro(eq(1L), eq(10L), any(ExpedienteMedico.class)))
                .thenReturn(DatosPrueba.expedienteCompleto());

        mockMvc.perform(post("/api/expedientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mascotaId\":1,\"veterinarioId\":10,\"descripcion\":\"Consulta\",\"diagnostico\":\"Otitis\",\"tratamiento\":\"Gotas\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.tratamiento").exists());

        when(expedienteService.agregarRegistro(eq(1L), eq(11L), any(ExpedienteMedico.class)))
                .thenThrow(new IllegalArgumentException("El registro médico debe incluir descripción, diagnóstico y tratamiento"));
        mockMvc.perform(post("/api/expedientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mascotaId\":1,\"veterinarioId\":11}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO no puede eliminar registros clínicos -> 403")
    void veterinarioNoElimina() throws Exception {
        mockMvc.perform(delete("/api/expedientes/1")).andExpect(status().isForbidden());
        verify(expedienteService, never()).eliminarRegistro(any());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    @DisplayName("ADMIN elimina un registro -> 204")
    void adminElimina() throws Exception {
        mockMvc.perform(delete("/api/expedientes/1")).andExpect(status().isNoContent());
        verify(expedienteService).eliminarRegistro(1L);
    }
}
