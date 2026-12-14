package com.petsalud.clinica.dto;

/** Vista mínima de una mascota recibida desde ms-usuarios. */
public record MascotaResumen(Long id, String nombre, String especie, Long propietarioId) {
}
