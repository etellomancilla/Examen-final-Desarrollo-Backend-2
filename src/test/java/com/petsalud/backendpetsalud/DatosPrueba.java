package com.petsalud.backendpetsalud;

import com.petsalud.backendpetsalud.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fábrica de objetos de prueba reutilizable (patrón Object Mother). */
public final class DatosPrueba {

    public static final String EMAIL_CLIENTE = "cliente@petsalud.cl";
    public static final String EMAIL_OTRO_CLIENTE = "otro@petsalud.cl";
    public static final String EMAIL_VETERINARIO = "vet@petsalud.cl";
    public static final String EMAIL_ADMIN = "admin@petsalud.cl";

    private DatosPrueba() {
    }

    public static Usuario cliente() {
        return usuario(1L, EMAIL_CLIENTE, "Ana", Rol.CLIENTE);
    }

    public static Usuario otroCliente() {
        return usuario(2L, EMAIL_OTRO_CLIENTE, "Pedro", Rol.CLIENTE);
    }

    public static Usuario veterinario() {
        return usuario(10L, EMAIL_VETERINARIO, "Dra. Rojas", Rol.VETERINARIO);
    }

    public static Usuario admin() {
        return usuario(100L, EMAIL_ADMIN, "Admin", Rol.ADMIN);
    }

    public static Usuario usuario(Long id, String email, String nombre, Rol rol) {
        return Usuario.builder().id(id).email(email).nombre(nombre).password("hash").rol(rol).build();
    }

    public static Mascota mascota(Long id, Usuario propietario) {
        Mascota m = Mascota.builder()
                .id(id).nombre("Firulais").especie("Perro").raza("Quiltro").sexo("M")
                .fechaNacimiento(LocalDate.now().minusYears(3))
                .build();
        m.asignarPropietario(propietario);
        return m;
    }

    public static Cita cita(Long id, Mascota mascota, Usuario veterinario) {
        return Cita.builder()
                .id(id).mascota(mascota).veterinario(veterinario)
                .fechaHora(LocalDateTime.now().plusDays(2).withNano(0))
                .motivo("Control anual")
                .build();
    }

    public static ExpedienteMedico expedienteCompleto() {
        return ExpedienteMedico.builder()
                .id(8L)
                .descripcion("Consulta por vómitos")
                .diagnostico("Gastroenteritis")
                .tratamiento("Dieta blanda + metoclopramida 3 días")
                .build();
    }

    public static Producto producto(Long id, String nombre, String precio, int stock) {
        return Producto.builder().id(id).nombre(nombre).precio(new BigDecimal(precio))
                .stock(stock).categoria("Alimentos").build();
    }
}
