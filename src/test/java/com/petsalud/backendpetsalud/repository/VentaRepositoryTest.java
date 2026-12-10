package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regresión del 500 en GET /api/ventas: las ventas deben llegar con sus productos ya cargados,
 * porque la respuesta (JSON + enlaces HATEOAS a cada producto) se arma fuera de la sesión de Hibernate.
 */
@DataJpaTest
@DisplayName("VentaRepository - carga de productos para serializar fuera de la sesión (H2)")
class VentaRepositoryTest {

    @Autowired private VentaRepository ventaRepository;
    @Autowired private TestEntityManager em;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        cliente = em.persist(Usuario.builder().email("c@petsalud.cl").password("x").rol(Rol.CLIENTE).build());
        Producto alimento = em.persist(Producto.builder().nombre("Alimento").precio(new BigDecimal("15990")).stock(5).build());
        Producto collar = em.persist(Producto.builder().nombre("Collar").precio(new BigDecimal("4990")).stock(5).build());
        em.persist(Venta.builder().usuario(cliente).productos(List.of(alimento, collar))
                .total(new BigDecimal("20980")).fecha(LocalDateTime.now()).build());
        em.flush();
        em.clear(); // simula una petición nueva: nada queda en el contexto de persistencia
    }

    private void assertProductosCargados(Venta venta) {
        em.detach(venta); // como si la sesión ya se hubiera cerrado al serializar
        assertThat(Hibernate.isInitialized(venta.getProductos())).isTrue();
        assertThat(venta.getProductos()).extracting(Producto::getNombre).containsExactlyInAnyOrder("Alimento", "Collar");
        assertThat(venta.getUsuario().getEmail()).isEqualTo("c@petsalud.cl");
    }

    @Test
    @DisplayName("findAll (GET /api/ventas) trae los productos cargados")
    void findAll() {
        List<Venta> ventas = ventaRepository.findAll();
        assertThat(ventas).hasSize(1);
        assertProductosCargados(ventas.get(0));
    }

    @Test
    @DisplayName("findById y findByUsuarioId también traen los productos cargados")
    void porIdYPorCliente() {
        Venta porCliente = ventaRepository.findByUsuarioId(cliente.getId()).get(0);
        assertProductosCargados(porCliente);
        em.clear();
        assertProductosCargados(ventaRepository.findById(porCliente.getId()).orElseThrow());
        em.clear();
        assertThat(ventaRepository.findByFechaBetween(LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1)))
                .hasSize(1).allSatisfy(this::assertProductosCargados);
    }
}
