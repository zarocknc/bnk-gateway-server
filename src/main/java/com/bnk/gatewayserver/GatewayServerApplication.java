package com.bnk.gatewayserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Punto de entrada del <b>API Gateway</b> de la plataforma BNK.
 *
 * <p>Construido sobre Spring Cloud Gateway (reactivo / WebFlux). Enruta las peticiones
 * HTTP entrantes hacia los microservicios de negocio usando URIs de discovery
 * ({@code lb://bnk-<servicio>}) resueltas vía Eureka. Cada ruta cuenta con un
 * {@code CircuitBreaker} + {@code TimeLimiter} de Resilience4j con timeout de 2s,
 * y redirige a {@code /fallback} cuando el servicio destino no responde a tiempo.</p>
 *
 * <p>Las rutas se declaran en {@code bnk-gateway-server.yml} (servido por Config Server),
 * no en código Java. Corren en el puerto {@code 8080}.</p>
 *
 * @author BNK infra-builder
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayServerApplication {

    /**
     * Método {@code main} que arranca la aplicación Spring Boot.
     *
     * @param args argumentos de línea de comandos (opcionales)
     */
    public static void main(String[] args) {
        SpringApplication.run(GatewayServerApplication.class, args);
    }
}
