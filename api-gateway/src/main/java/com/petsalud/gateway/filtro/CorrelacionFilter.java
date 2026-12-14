package com.petsalud.gateway.filtro;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Asigna un identificador de correlación a cada petición (o respeta el que venga), lo envía al microservicio
 * y lo devuelve al cliente; registra método, ruta, código y duración. Permite seguir una operación entre servicios.
 */
@Component
public class CorrelacionFilter implements GlobalFilter, Ordered {

    public static final String CABECERA = "X-Correlation-Id";
    private static final Logger log = LoggerFactory.getLogger(CorrelacionFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String recibido = exchange.getRequest().getHeaders().getFirst(CABECERA);
        String id = recibido == null || recibido.isBlank() ? UUID.randomUUID().toString() : recibido;
        ServerHttpRequest peticion = exchange.getRequest().mutate().headers(h -> h.set(CABECERA, id)).build();
        exchange.getResponse().getHeaders().set(CABECERA, id);
        long inicio = System.nanoTime();
        return chain.filter(exchange.mutate().request(peticion).build())
                .doFinally(senal -> log.info("[{}] {} {} -> {} ({} ms)", id, peticion.getMethod(), peticion.getURI().getPath(),
                        exchange.getResponse().getStatusCode(), (System.nanoTime() - inicio) / 1_000_000));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
