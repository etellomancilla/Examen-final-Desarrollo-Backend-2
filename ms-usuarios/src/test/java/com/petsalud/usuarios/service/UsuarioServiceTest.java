package com.petsalud.usuarios.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsuarioService - registro con consentimiento, personal y anonimización")
class UsuarioServiceTest {

    @Mock private UsuarioRepository repo;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(repo, encoder);
    }

    private RegistroRequest registro(Boolean consiente, Boolean promos) {
        return new RegistroRequest("Ana@Mail.cl", "ClaveSegura2026", "Ana", "Pérez", "+569", "Dir", consiente, promos);
    }

    @Test
    @DisplayName("Registro: crea CLIENTE con BCrypt, email normalizado y fecha de consentimiento")
    void registro() {
        when(repo.findByEmail("ana@mail.cl")).thenReturn(Optional.empty());
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario u = service.registrarCliente(registro(true, null));

        assertThat(u.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(u.getEmail()).isEqualTo("ana@mail.cl");
        assertThat(encoder.matches("ClaveSegura2026", u.getPassword())).isTrue();
        assertThat(u.getFechaConsentimiento()).isNotNull();
        assertThat(u.isRecibirPromociones()).isTrue();
    }

    @Test
    @DisplayName("Registro: puede oponerse a recibir promociones desde el inicio")
    void registroSinPromociones() {
        when(repo.findByEmail(any())).thenReturn(Optional.empty());
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.registrarCliente(registro(true, false)).isRecibirPromociones()).isFalse();
    }

    @Test
    @DisplayName("Error: registro sin aceptar la política de datos personales")
    void sinConsentimiento() {
        assertThatThrownBy(() -> service.registrarCliente(registro(false, true)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("política");
        assertThatThrownBy(() -> service.registrarCliente(registro(null, true))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("Alta de personal con su rol; error sin rol")
    void crearConRol() {
        when(repo.findByEmail(any())).thenReturn(Optional.empty());
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario vet = Usuario.builder().id(99L).email("vet2@petsalud.cl").password("ClaveVet2026").rol(Rol.VETERINARIO).activo(false).build();
        Usuario creado = service.crearConRol(vet);
        assertThat(creado.getRol()).isEqualTo(Rol.VETERINARIO);
        assertThat(creado.getId()).isNull();
        assertThat(creado.isActivo()).isTrue();
        assertThatThrownBy(() -> service.crearConRol(Usuario.builder().email("x@y.cl").password("ClaveLarga1").build()))
                .hasMessageContaining("rol");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"sin-arroba", "a@b", "con espacio@x.cl"})
    @DisplayName("Error: email inválido")
    void emailInvalido(String email) {
        assertThatThrownBy(() -> service.crearConRol(Usuario.builder().email(email).password("ClaveLarga1").rol(Rol.ADMIN).build()))
                .hasMessage("Email inválido");
    }

    @Test
    @DisplayName("Error: contraseña corta o email ya registrado")
    void passwordYDuplicado() {
        assertThatThrownBy(() -> service.crearConRol(Usuario.builder().email("x@y.cl").password("corta").rol(Rol.ADMIN).build()))
                .hasMessageContaining("8 caracteres");
        when(repo.findByEmail("ana@mail.cl")).thenReturn(Optional.of(Datos.ana()));
        assertThatThrownBy(() -> service.registrarCliente(registro(true, true))).hasMessageContaining("ya está registrado");
    }

    @Test
    @DisplayName("Actualizar perfil cambia solo lo enviado; una cuenta eliminada no se modifica (409)")
    void actualizarPerfil() {
        Usuario ana = Datos.ana();
        when(repo.findById(5L)).thenReturn(Optional.of(ana));
        when(repo.save(ana)).thenReturn(ana);
        Usuario r = service.actualizarPerfil(5L, new ActualizarPerfilRequest(null, "Soto", "+56900", null, false));
        assertThat(r.getApellido()).isEqualTo("Soto");
        assertThat(r.getNombre()).isEqualTo("Nombre5");
        assertThat(r.isRecibirPromociones()).isFalse();
        Usuario r2 = service.actualizarPerfil(5L, new ActualizarPerfilRequest("Ana", null, null, "Calle 2", null));
        assertThat(r2.getDireccion()).isEqualTo("Calle 2");

        ana.setActivo(false);
        assertThatThrownBy(() -> service.actualizarPerfil(5L, new ActualizarPerfilRequest("X", null, null, null, null)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Anonimizar: borra datos identificables, desactiva la cuenta y cambia la contraseña")
    void anonimizar() {
        Usuario ana = Datos.ana();
        ana.setTelefono("+569");
        when(repo.findById(5L)).thenReturn(Optional.of(ana));
        when(repo.save(ana)).thenReturn(ana);
        Usuario r = service.anonimizar(5L);
        assertThat(r.getEmail()).isEqualTo("eliminado-5@anonimo.petsalud.cl");
        assertThat(r.getTelefono()).isNull();
        assertThat(r.isActivo()).isFalse();
        assertThat(r.isRecibirPromociones()).isFalse();
        assertThat(r.getPassword()).isNotEqualTo("hash");
    }

    @Test
    @DisplayName("Listar (todos o por rol) y error de usuario inexistente")
    void listarYNoEncontrado() {
        when(repo.findAll()).thenReturn(List.of(Datos.ana()));
        when(repo.findByRolAndActivoTrue(Rol.CLIENTE)).thenReturn(List.of(Datos.ana(), Datos.pedro()));
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThat(service.listar(null)).hasSize(1);
        assertThat(service.listar(Rol.CLIENTE)).hasSize(2);
        assertThat(service.obtener(9L)).isEmpty();
        assertThatThrownBy(() -> service.obtenerObligatorio(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
