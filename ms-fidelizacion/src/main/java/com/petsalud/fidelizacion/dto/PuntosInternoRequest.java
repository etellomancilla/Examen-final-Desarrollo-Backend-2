package com.petsalud.fidelizacion.dto;

import com.petsalud.fidelizacion.entity.OrigenPuntos;

/** Acreditación de puntos que envían ms-comercial (compras) y ms-clinica (servicios). */
public record PuntosInternoRequest(Long usuarioId, Integer puntos, OrigenPuntos origen, String descripcion, String referencia) {
}
