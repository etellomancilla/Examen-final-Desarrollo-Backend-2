package com.petsalud.common.integracion;

import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.common.web.ServicioNoDisponibleException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Base para la comunicación síncrona (REST) entre microservicios.
 * Cada llamada viaja con un token de servicio (rol SERVICIO), que solo habilita los endpoints /api/internal/**.
 * Traduce los errores: 404 -> RecursoNoEncontradoException; caída o 5xx -> ServicioNoDisponibleException (503).
 */
public abstract class ClienteServicio {

    private final RestClient restClient;
    private final JwtService jwtService;
    private final String nombreServicioDestino;

    protected ClienteServicio(RestClient.Builder builder, String baseUrl, JwtService jwtService, String nombreServicioDestino) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.jwtService = jwtService;
        this.nombreServicioDestino = nombreServicioDestino;
    }

    protected <T> T get(String ruta, Class<T> tipo, Object... variables) {
        try {
            return restClient.get().uri(ruta, variables)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generarTokenServicio(origen()))
                    .retrieve().body(tipo);
        } catch (RestClientException e) {
            throw traducir(e);
        }
    }

    protected <T> T get(String ruta, ParameterizedTypeReference<T> tipo, Object... variables) {
        try {
            return restClient.get().uri(ruta, variables)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generarTokenServicio(origen()))
                    .retrieve().body(tipo);
        } catch (RestClientException e) {
            throw traducir(e);
        }
    }

    protected <T> T post(String ruta, Object cuerpo, Class<T> tipo) {
        try {
            return restClient.post().uri(ruta)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generarTokenServicio(origen()))
                    .body(cuerpo).retrieve().body(tipo);
        } catch (RestClientException e) {
            throw traducir(e);
        }
    }

    /** Nombre del servicio que llama (va como "sub" del token de servicio, útil en los logs del destino). */
    protected abstract String origen();

    RuntimeException traducir(RestClientException e) {
        if (e instanceof HttpClientErrorException.NotFound) {
            return new RecursoNoEncontradoException(extraerMensaje((RestClientResponseException) e, "Recurso no encontrado en " + nombreServicioDestino));
        }
        if (e instanceof HttpClientErrorException cliente && cliente.getStatusCode().isSameCodeAs(HttpStatus.BAD_REQUEST)) {
            return new IllegalArgumentException(extraerMensaje(cliente, "Solicitud inválida para " + nombreServicioDestino));
        }
        if (e instanceof HttpClientErrorException cliente && cliente.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)) {
            return new IllegalStateException(extraerMensaje(cliente, "Conflicto en " + nombreServicioDestino));
        }
        String detalle = e instanceof ResourceAccessException ? "no responde" : "respondió con error";
        return new ServicioNoDisponibleException("El servicio " + nombreServicioDestino + " " + detalle, e);
    }

    private static String extraerMensaje(RestClientResponseException e, String porDefecto) {
        String cuerpo = e.getResponseBodyAsString();
        int i = cuerpo.indexOf("\"mensaje\":\"");
        if (i >= 0) {
            int inicio = i + 11;
            int fin = cuerpo.indexOf('"', inicio);
            if (fin > inicio) {
                return cuerpo.substring(inicio, fin);
            }
        }
        return porDefecto;
    }
}
