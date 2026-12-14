package com.petsalud.usuarios.dto;

import com.petsalud.usuarios.entity.Mascota;

/** Vista mínima de una mascota para otros microservicios. */
public record MascotaInterna(Long id, String nombre, String especie, Long propietarioId) {

    public static MascotaInterna de(Mascota m) {
        return new MascotaInterna(m.getId(), m.getNombre(), m.getEspecie(), m.getPropietarioId());
    }
}
