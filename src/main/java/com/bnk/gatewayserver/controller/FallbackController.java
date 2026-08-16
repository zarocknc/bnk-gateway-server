package com.bnk.gatewayserver.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

/**
 * Controlador de <b>fallback global</b> del API Gateway.
 *
 * <p>Cuando el {@code CircuitBreaker} de Resilience4j se abre o el timeout de 2s se
 * agota, las rutas redirigen la petición a {@code forward:/fallback}. Este endpoint
 * devuelve siempre HTTP 503 con un cuerpo JSON informativo, evitando que el cliente
 * reciba un error de conexión sin formato.</p>
 *
 * @author BNK infra-builder
 */
@RestController
public class FallbackController {

    /**
     * Respuesta de fallback estándar del gateway.
     *
     * @return un {@link Mono} con el estado 503 y el detalle del error
     */
    @GetMapping("/fallback")
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Mono<Map<String, Object>> fallback() {
        return Mono.just(Map.of(
            "status", 503,
            "error", "Service unavailable",
            "message", "Try again later"
        ));
    }
}
