package com.petsalud.usuarios;

import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;

import java.time.LocalDate;

/** Datos de prueba reutilizables. */
public final class Datos {
    private Datos() {
    }

    public static Usuario usuario(long id, String email, Rol rol) {
        return Usuario.builder().id(id).email(email).password("hash").nombre("Nombre" + id).rol(rol).build();
    }

    public static Usuario ana() {
        return usuario(5L, "ana@mail.cl", Rol.CLIENTE);
    }

    public static Usuario pedro() {
        return usuario(6L, "pedro@mail.cl", Rol.CLIENTE);
    }

    public static Mascota firulais() {
        return Mascota.builder().id(1L).nombre("Firulais").especie("Perro").raza("Quiltro")
                .fechaNacimiento(LocalDate.now().minusYears(3)).sexo("M").propietario(ana()).build();
    }
}
