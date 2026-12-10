package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas unitarias de los ensambladores HATEOAS: qué enlaces se generan según
 * el estado del recurso y el rol del usuario autenticado.
 */
@DisplayName("Ensambladores HATEOAS")
class ModelAssemblersTest {

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    private static void comoRol(String rol) {
        TestingAuthenticationToken token = new TestingAuthenticationToken("usuario@petsalud.cl", "x", rol);
        token.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(token);
    }

    private static List<String> rels(RepresentationModel<?> modelo) {
        return modelo.getLinks().stream().map(l -> l.getRel().value()).toList();
    }

    private static String href(RepresentationModel<?> modelo, String rel) {
        return modelo.getRequiredLink(rel).getHref();
    }

    private Cita citaAgendada() {
        return DatosPrueba.cita(15L, DatosPrueba.mascota(1L, DatosPrueba.cliente()), DatosPrueba.veterinario());
    }

    @Nested
    @DisplayName("Cita")
    class CitaEnlaces {
        private final CitaModelAssembler assembler = new CitaModelAssembler();

        @Test
        @DisplayName("VETERINARIO con cita AGENDADA: navega a mascota, expediente y agenda, y puede completar o cancelar")
        void veterinarioCitaAgendada() {
            comoRol("VETERINARIO");
            EntityModel<Cita> modelo = assembler.toModel(citaAgendada());

            assertThat(rels(modelo)).containsExactly("self", "mascota", "citas-mascota", "expediente-mascota",
                    "agenda-veterinario", "completar", "cancelar", "citas");
            assertThat(href(modelo, "self")).endsWith("/api/citas/15");
            assertThat(href(modelo, "mascota")).endsWith("/api/mascotas/1");
            assertThat(href(modelo, "expediente-mascota")).endsWith("/api/expedientes/mascota/1");
            assertThat(href(modelo, "agenda-veterinario")).endsWith("/api/citas/veterinario/10");
            assertThat(href(modelo, "completar")).endsWith("/api/citas/15/estado?estado=COMPLETADA");
        }

        @Test
        @DisplayName("CLIENTE: no recibe enlaces que le darían 403 (expediente, agenda, completar, colección)")
        void clienteSinEnlacesProhibidos() {
            comoRol("CLIENTE");
            EntityModel<Cita> modelo = assembler.toModel(citaAgendada());

            assertThat(rels(modelo)).containsExactly("self", "mascota", "citas-mascota", "cancelar");
        }

        @Test
        @DisplayName("Una cita COMPLETADA o CANCELADA ya no ofrece completar ni cancelar")
        void citaFinalizadaSinAcciones() {
            comoRol("ADMIN");
            Cita completada = citaAgendada();
            completada.completar();
            Cita cancelada = citaAgendada();
            cancelada.cancelar();

            assertThat(rels(assembler.toModel(completada))).doesNotContain("completar", "cancelar").contains("self", "mascota");
            assertThat(rels(assembler.toModel(cancelada))).doesNotContain("completar", "cancelar");
        }

        @Test
        @DisplayName("Sin mascota ni veterinario asociados solo se generan self y las acciones")
        void citaSinRelaciones() {
            comoRol("VETERINARIO");
            Cita cita = Cita.builder().id(7L).motivo("x").build();
            assertThat(rels(assembler.toModel(cita))).containsExactly("self", "completar", "cancelar", "citas");
        }
    }

    @Nested
    @DisplayName("Mascota")
    class MascotaEnlaces {
        private final MascotaModelAssembler assembler = new MascotaModelAssembler();

        @Test
        @DisplayName("CLIENTE: ve sus citas, las mascotas del dueño y puede agendar; no ve el expediente")
        void cliente() {
            comoRol("CLIENTE");
            EntityModel<Mascota> modelo = assembler.toModel(DatosPrueba.mascota(1L, DatosPrueba.cliente()));
            assertThat(rels(modelo)).containsExactly("self", "mascotas-propietario", "citas", "agendar-cita");
            assertThat(href(modelo, "mascotas-propietario")).endsWith("/api/mascotas/propietario/1");
        }

        @Test
        @DisplayName("VETERINARIO: ve el expediente y la colección, pero no agenda citas")
        void veterinario() {
            comoRol("VETERINARIO");
            EntityModel<Mascota> modelo = assembler.toModel(DatosPrueba.mascota(1L, DatosPrueba.cliente()));
            assertThat(rels(modelo)).contains("expediente", "mascotas").doesNotContain("agendar-cita");
        }

        @Test
        @DisplayName("Mascota sin propietario no genera el enlace mascotas-propietario")
        void sinPropietario() {
            comoRol("ADMIN");
            Mascota mascota = Mascota.builder().id(2L).nombre("Luna").build();
            assertThat(rels(assembler.toModel(mascota))).doesNotContain("mascotas-propietario")
                    .contains("self", "citas", "agendar-cita", "expediente", "mascotas");
        }
    }

    @Nested
    @DisplayName("Expediente médico")
    class ExpedienteEnlaces {
        @Test
        @DisplayName("Desde un registro se llega a la mascota, su historial completo y sus citas")
        void enlaces() {
            comoRol("VETERINARIO");
            ExpedienteMedico registro = DatosPrueba.expedienteCompleto();
            registro.setMascota(DatosPrueba.mascota(1L, DatosPrueba.cliente()));
            EntityModel<ExpedienteMedico> modelo = new ExpedienteMedicoModelAssembler().toModel(registro);

            assertThat(rels(modelo)).containsExactly("self", "mascota", "historial-mascota", "citas-mascota", "expedientes");
            assertThat(href(modelo, "self")).endsWith("/api/expedientes/8");
            assertThat(rels(new ExpedienteMedicoModelAssembler().toModel(DatosPrueba.expedienteCompleto())))
                    .containsExactly("self", "expedientes");
        }
    }

    @Nested
    @DisplayName("Venta y producto")
    class VentaEnlaces {
        @Test
        @DisplayName("Una venta enlaza una sola vez cada producto distinto, al cliente y a su saldo de puntos")
        void venta() {
            comoRol("CLIENTE");
            Producto alimento = DatosPrueba.producto(1L, "Alimento", "15990", 5);
            Producto collar = DatosPrueba.producto(4L, "Collar", "4990", 5);
            Venta venta = Venta.builder().id(50L).usuario(DatosPrueba.cliente())
                    .productos(List.of(alimento, alimento, collar)).build();

            EntityModel<Venta> modelo = new VentaModelAssembler().toModel(venta);

            List<Link> productos = modelo.getLinks("producto");
            assertThat(productos).extracting(Link::getHref)
                    .hasSize(2).anyMatch(h -> h.endsWith("/api/productos/1")).anyMatch(h -> h.endsWith("/api/productos/4"));
            assertThat(href(modelo, "ventas-cliente")).endsWith("/api/ventas/usuario/1");
            assertThat(href(modelo, "saldo-puntos")).endsWith("/api/recompensas/usuario/1/saldo");
            assertThat(rels(modelo)).doesNotContain("ventas");
        }

        @Test
        @DisplayName("ADMIN recibe la colección de ventas; una venta sin datos solo tiene self y colección")
        void ventaAdmin() {
            comoRol("ADMIN");
            Venta venta = new Venta();
            venta.setId(51L);
            venta.setProductos(null);
            assertThat(rels(new VentaModelAssembler().toModel(venta))).containsExactly("self", "ventas");
        }

        @Test
        @DisplayName("Un producto enlaza a su categoría y al catálogo")
        void producto() {
            ProductoModelAssembler assembler = new ProductoModelAssembler();
            EntityModel<Producto> modelo = assembler.toModel(DatosPrueba.producto(1L, "Alimento", "15990", 5));
            assertThat(href(modelo, "misma-categoria")).endsWith("/api/productos/categoria?categoria=Alimentos");
            assertThat(rels(assembler.toModel(Producto.builder().id(2L).build()))).containsExactly("self", "productos");
        }
    }

    @Nested
    @DisplayName("Recompensas, notificaciones y usuarios")
    class OtrosEnlaces {
        private final RecompensaModelAssembler recompensas = new RecompensaModelAssembler();

        @Test
        @DisplayName("Saldo con puntos: el cliente recibe la acción canjear; sin puntos, no")
        void saldo() {
            comoRol("CLIENTE");
            EntityModel<SaldoPuntos> conPuntos = recompensas.toModel(new SaldoPuntos(1L, 300, 100, 200));
            assertThat(rels(conPuntos)).containsExactly("self", "movimientos", "canjear");
            assertThat(href(conPuntos, "canjear")).endsWith("/api/recompensas/usuario/1/canje");
            assertThat(rels(recompensas.toModel(new SaldoPuntos(1L, 100, 100, 0)))).doesNotContain("canjear");
        }

        @Test
        @DisplayName("Un VETERINARIO no recibe la acción canjear aunque haya saldo")
        void saldoVeterinario() {
            comoRol("VETERINARIO");
            assertThat(rels(recompensas.toModel(new SaldoPuntos(1L, 300, 0, 300)))).doesNotContain("canjear");
        }

        @Test
        @DisplayName("Un movimiento enlaza a los movimientos y al saldo del cliente; ADMIN además a la colección")
        void movimiento() {
            comoRol("ADMIN");
            Recompensa r = Recompensa.builder().id(12L).puntos(100).usuario(DatosPrueba.cliente()).build();
            assertThat(rels(recompensas.toModel(r))).containsExactly("self", "movimientos-usuario", "saldo", "recompensas");
            SecurityContextHolder.clearContext();
            assertThat(rels(recompensas.toModel(Recompensa.builder().id(13L).build()))).containsExactly("self");
        }

        @Test
        @DisplayName("Una notificación no leída ofrece marcar-leida; una leída, no")
        void notificacion() {
            NotificacionModelAssembler assembler = new NotificacionModelAssembler();
            Notificacion noLeida = Notificacion.builder().id(4L).leida(false).usuario(DatosPrueba.cliente()).build();
            Notificacion leida = Notificacion.builder().id(5L).leida(true).build();

            assertThat(rels(assembler.toModel(noLeida)))
                    .containsExactly("self", "notificaciones-usuario", "no-leidas", "marcar-leida");
            assertThat(rels(assembler.toModel(leida))).containsExactly("self");
        }

        @Test
        @DisplayName("Un usuario enlaza a sus mascotas, ventas, puntos y notificaciones; ADMIN además a la colección")
        void usuario() {
            UsuarioModelAssembler assembler = new UsuarioModelAssembler();
            comoRol("ADMIN");
            assertThat(rels(assembler.toModel(DatosPrueba.cliente())))
                    .containsExactly("self", "mascotas", "ventas", "saldo-puntos", "notificaciones", "usuarios");
            comoRol("CLIENTE");
            assertThat(rels(assembler.toModel(DatosPrueba.cliente()))).doesNotContain("usuarios");
        }
    }

    @Nested
    @DisplayName("Permisos")
    class PermisosTest {
        @Test
        @DisplayName("Sin sesión o con sesión no autenticada no se otorga ningún rol")
        void sinSesion() {
            assertThat(Permisos.tieneAlgunRol("ADMIN")).isFalse();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("x", "y"));
            assertThat(Permisos.esAdmin()).isFalse(); // token creado sin autenticar
            comoRol("ADMIN");
            assertThat(Permisos.esAdmin()).isTrue();
            assertThat(Permisos.esPersonalClinico()).isTrue();
        }
    }
}
