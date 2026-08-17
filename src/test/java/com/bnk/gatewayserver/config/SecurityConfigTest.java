package com.bnk.gatewayserver.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Pruebas de integración del {@link SecurityConfig} (Part III).
 *
 * <p>Verifica que el filtro OAuth2 Resource Server del gateway rechaza peticiones
 * sin token JWT (401) y acepta las que portan un token HS256 válido firmado con
 * el mismo secreto que {@code bnk-auth-service}.</p>
 *
 * <p>El contexto se ejecuta sin Eureka ni Config Server ({@code @TestPropertySource})
 * para ser hermético; el secreto se lee del {@code application.yml} local (fallback).
 * Las rutas se vacían ({@code spring.cloud.gateway.routes=}) para evitar que el
 * gateway intente conectar con backends que no existen; las respuestas serán 404
 * (no hay ruta) o 403/401 (seguridad), según corresponda. Los tokens válidos se
 * firman con HS512, el mismo algoritmo que jjwt 0.12 elige en bnk-auth-service.</p>
 *
 * @author BNK infra-builder
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.gateway.routes="
})
class SecurityConfigTest {

    /** Secreto compartido (identical to bnk.jwt.secret in application.yml). */
    private static final String JWT_SECRET =
            "bnk-auth-service-dev-secret-key-change-me-2025-part3-0123456789abcdef";

    @LocalServerPort
    private int port;

    private WebTestClient webTestClient;

    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        signingKey =
                new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
    }

    /**
     * Genera un token HS512 JWT válido con el secreto compartido (mismo
     * algoritmo que selecciona jjwt 0.12 en bnk-auth-service para claves de
     * 64 bytes).
     *
     * @param subject el "sub" del token (p. ej. un username)
     * @return el JWT compacto (JWS)
     */
    private String generateValidToken(String subject) {
        long nowMs = System.currentTimeMillis();
        return Jwts.builder()
                .subject(subject)
                .issuedAt(new Date(nowMs))
                .expiration(new Date(nowMs + 3600000))
                .signWith(signingKey, Jwts.SIG.HS512)
                .compact();
    }

    /** Verifica que la respuesta NO es 401. */
    private void assertNotUnauthorized(HttpStatusCode status, String description) {
        assertThat(status.value())
                .as(description)
                .isNotEqualTo(401);
    }

    // ------------------------------------------------------------------
    // Rutas públicas — no requieren JWT; el gateway responde 404 (no hay
    // ruta) pero NUNCA 401
    // ------------------------------------------------------------------

    @Test
    @DisplayName("GET /fallback sin token → no 401 (ruta pública)")
    void publicPath_fallbackWithoutToken_shouldNotReturn401() {
        HttpStatusCode status = webTestClient.get()
                .uri("/fallback")
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "fallback is public, not 401");
    }

    @Test
    @DisplayName("GET /auth/login sin token → no 401 (ruta pública)")
    void publicPath_authWithoutToken_shouldNotReturn401() {
        // Sin backend de auth-service, el gateway devuelve 404 (no hay ruta),
        // pero la seguridad NO debe bloquear con 401.
        HttpStatusCode status = webTestClient.get()
                .uri("/auth/login")
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "auth path is public, not 401");
    }

    @Test
    @DisplayName("GET /actuator/info sin token → no 401 (ruta pública)")
    void publicPath_actuatorWithoutToken_shouldNotReturn401() {
        HttpStatusCode status = webTestClient.get()
                .uri("/actuator/info")
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "actuator is public, not 401");
    }

    // ------------------------------------------------------------------
    // Rutas protegidas — requieren JWT válido
    // ------------------------------------------------------------------

    @Test
    @DisplayName("GET /clients sin token → 401 Unauthorized")
    void protectedPath_withoutToken_shouldReturn401() {
        webTestClient.get()
                .uri("/clients")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /clients con token HS256 válido → no 401 (seguridad pasa, 404 sin ruta)")
    void protectedPath_withValidToken_shouldPassSecurity() {
        String token = generateValidToken("testuser");

        // Con token válido el filtro de seguridad deja pasar; sin ruta definida
        // el gateway devuelve 404, pero NUNCA 401.
        HttpStatusCode status = webTestClient.get()
                .uri("/clients")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "valid token must not be rejected with 401");
    }

    @Test
    @DisplayName("GET /debit-cards sin token → 401 Unauthorized")
    void protectedPath_debitcardsWithoutToken_shouldReturn401() {
        webTestClient.get()
                .uri("/debit-cards")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /debit-cards con token HS256 válido → no 401 (seguridad pasa)")
    void protectedPath_debitcardsWithValidToken_shouldPassSecurity() {
        String token = generateValidToken("testuser");

        HttpStatusCode status = webTestClient.get()
                .uri("/debit-cards")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "valid token must not be rejected with 401");
    }

    @Test
    @DisplayName("GET /yanki sin token → 401 Unauthorized")
    void protectedPath_yankiWithoutToken_shouldReturn401() {
        webTestClient.get()
                .uri("/yanki")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /yanki con token HS256 válido → no 401 (seguridad pasa)")
    void protectedPath_yankiWithValidToken_shouldPassSecurity() {
        String token = generateValidToken("testuser");

        HttpStatusCode status = webTestClient.get()
                .uri("/yanki")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "valid token must not be rejected with 401");
    }

    @Test
    @DisplayName("GET /reports sin token → 401 Unauthorized")
    void protectedPath_reportsWithoutToken_shouldReturn401() {
        webTestClient.get()
                .uri("/reports")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /reports con token HS256 válido → no 401 (seguridad pasa)")
    void protectedPath_reportsWithValidToken_shouldPassSecurity() {
        String token = generateValidToken("testuser");

        HttpStatusCode status = webTestClient.get()
                .uri("/reports")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .returnResult(String.class)
                .getStatus();
        assertNotUnauthorized(status, "valid token must not be rejected with 401");
    }

    @Test
    @DisplayName("GET /clients con token firmado con secreto incorrecto → 401")
    void protectedPath_withWrongSecretToken_shouldReturn401() {
        SecretKey wrongKey =
                new SecretKeySpec(
                        "wrong-secret-key-with-more-than-64-bytes-just-for-hs512-testing!".getBytes(
                                StandardCharsets.UTF_8),
                        "HmacSHA512");

        String badToken = Jwts.builder()
                .subject("testuser")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(wrongKey, Jwts.SIG.HS512)
                .compact();

        webTestClient.get()
                .uri("/clients")
                .header("Authorization", "Bearer " + badToken)
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
