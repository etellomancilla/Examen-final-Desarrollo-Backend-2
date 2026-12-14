package com.petsalud.usuarios.service;

import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.MisDatosResponse;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.MascotaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PrivacidadService - derechos del titular de los datos")
class PrivacidadServiceTest {

    @Mock private UsuarioService usuarios;
    @Mock private MascotaRepository mascotas;
    @InjectMocks private PrivacidadService service;

    @Test
    @DisplayName("Acceso y portabilidad: exporta usuario, mascotas y fecha de consentimiento")
    void exportar() {
        Usuario ana = Datos.ana();
        ana.setFechaConsentimiento(LocalDateTime.of(2026, 12, 1, 10, 0));
        when(usuarios.obtenerObligatorio(5L)).thenReturn(ana);
        when(mascotas.findByPropietario_Id(5L)).thenReturn(List.of(Datos.firulais()));
        MisDatosResponse r = service.exportar(5L);
        assertThat(r.usuario()).isSameAs(ana);
        assertThat(r.mascotas()).hasSize(1);
        assertThat(r.fechaConsentimiento()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0));
        assertThat(r.fechaExportacion()).isNotNull();
    }

    @Test
    @DisplayName("Rectificación y supresión delegan en UsuarioService")
    void rectificarYSuprimir() {
        ActualizarPerfilRequest cambios = new ActualizarPerfilRequest("A", null, null, null, false);
        service.rectificar(5L, cambios);
        service.suprimir(5L);
        verify(usuarios).actualizarPerfil(5L, cambios);
        verify(usuarios).anonimizar(5L);
    }
}
