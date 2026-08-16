package com.bnk.gatewayserver.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Pruebas del {@link FallbackController} con {@code @WebFluxTest} + {@code WebTestClient}.
 *
 * <p>Verifica que el endpoint {@code /fallback} responde siempre HTTP 503 con el cuerpo
 * JSON estándar del gateway.</p>
 */
@WebFluxTest(FallbackController.class)
class FallbackControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void fallbackShouldReturn503WithJsonBody() {
        webTestClient.get()
            .uri("/fallback")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
            .expectBody()
            .jsonPath("$.status").isEqualTo(503)
            .jsonPath("$.error").isEqualTo("Service unavailable")
            .jsonPath("$.message").isEqualTo("Try again later");
    }
}
