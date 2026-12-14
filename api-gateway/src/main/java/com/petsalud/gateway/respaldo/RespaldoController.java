package com.petsalud.gateway.respaldo;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Respuesta de respaldo del circuit breaker: cuando un microservicio no responde (caído o lento),
 * el gateway devuelve 503 con el mismo formato de error que usan los servicios, en vez de un 500 genérico.
 */
@RestController
public class RespaldoController {

    @RequestMapping(value = "/fallback/{servicio}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> servicioNoDisponible(@PathVariable String servicio) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("timestamp", LocalDateTime.now().toString());
        cuerpo.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        cuerpo.put("error", HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase());
        cuerpo.put("mensaje", servicio + " no está disponible en este momento. Intente nuevamente en unos minutos");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(cuerpo);
    }
}
