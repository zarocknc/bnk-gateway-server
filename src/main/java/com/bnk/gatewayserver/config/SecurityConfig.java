package com.bnk.gatewayserver.config;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Configuración de seguridad del <b>API Gateway</b> (Parte III).
 *
 * <p>Valida el JWT en el borde antes de enrutar hacia los microservicios de negocio.
 * Usa el esquema OAuth2 Resource Server (reactivo) con un {@link ReactiveJwtDecoder}
 * de firma simétrica HS512, de modo que el gateway acepta únicamente los tokens
 * emitidos por {@code bnk-auth-service} con el mismo secreto compartido
 * ({@code bnk.jwt.secret}).</p>
 *
 * <p>Endpoints públicos (sin token): {@code /auth/**} (login/registro), el fallback
 * del CircuitBreaker ({@code /fallback}), Actuator y la documentación OpenAPI/Swagger.</p>
 *
 * @author BNK infra-builder
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** Rutas accesibles sin autenticación (login, salud, fallback, docs). */
    private static final String[] PUBLIC_PATHS = {
        "/auth/**",
        "/actuator/**",
        "/fallback",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/webjars/**"
    };

    private final String jwtSecret;

    /**
     * Constructor con el secreto HS256 compartido (fuente: Config Server).
     *
     * @param jwtSecret secreto simétrico {@code bnk.jwt.secret} (mín. 32 bytes)
     */
    public SecurityConfig(@Value("${bnk.jwt.secret}") String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    /**
     * Decodificador reactivo de JWT HS512 (Nimbus) con el secreto compartido.
     *
     * <p>Equivalente a {@code Keys.hmacShaKeyFor(...)} de jjwt: construye un
     * {@link SecretKeySpec} {@code HmacSHA512} a partir de los bytes del secreto.
     * HS512 es el algoritmo que jjwt 0.12 selecciona automáticamente para
     * secretos de 64 bytes (el tamaño de {@code bnk.jwt.secret}), por lo que el
     * decoder debe validarlo con {@link MacAlgorithm#HS512}.</p>
     *
     * @return el {@link ReactiveJwtDecoder} de firma simétrica
     */
    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {
        SecretKey secretKey =
            new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        return NimbusReactiveJwtDecoder.withSecretKey(secretKey)
            .macAlgorithm(MacAlgorithm.HS512)
            .build();
    }

    /**
     * Cadena de filtros de seguridad reactiva.
     *
     * <ul>
     *   <li>CSRF deshabilitado (API sin estado).</li>
     *   <li>{@code permitAll} sobre {@link #PUBLIC_PATHS}.</li>
     *   <li>Todo lo demás requiere {@code Authorization: Bearer <jwt>}.</li>
     *   <li>HTTP Basic y form-login deshabilitados.</li>
     * </ul>
     *
     * @param http constructor reactivo de seguridad
     * @return la cadena de filtros
     */
    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers(PUBLIC_PATHS).permitAll()
                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .build();
    }
}
