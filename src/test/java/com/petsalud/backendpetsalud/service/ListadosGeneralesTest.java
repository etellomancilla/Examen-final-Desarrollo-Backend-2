package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Listados generales agregados para GET /api/citas, /api/expedientes y /api/mascotas. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Listados generales de citas, expedientes y mascotas")
class ListadosGeneralesTest {

    @Mock private CitaRepository citaRepository;
    @Mock private ExpedienteMedicoRepository expedienteRepository;
    @Mock private MascotaRepository mascotaRepository;
    @InjectMocks private CitaServiceImpl citaService;
    @InjectMocks private ExpedienteMedicoServiceImpl expedienteService;
    @InjectMocks private MascotaServiceImpl mascotaService;

    @Test
    @DisplayName("Cada servicio devuelve todos los registros del repositorio")
    void listados() {
        Mascota mascota = DatosPrueba.mascota(1L, DatosPrueba.cliente());
        Cita cita = DatosPrueba.cita(1L, mascota, DatosPrueba.veterinario());
        ExpedienteMedico registro = DatosPrueba.expedienteCompleto();
        when(citaRepository.findAll()).thenReturn(List.of(cita));
        when(expedienteRepository.findAll()).thenReturn(List.of(registro));
        when(mascotaRepository.findAll()).thenReturn(List.of(mascota));

        assertThat(citaService.listarTodas()).containsExactly(cita);
        assertThat(expedienteService.listarTodos()).containsExactly(registro);
        assertThat(mascotaService.listarTodas()).containsExactly(mascota);
    }
}
