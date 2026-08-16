package com.bnk.gatewayserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * Prueba de sanidad del contexto de {@link GatewayServerApplication}.
 *
 * <p>Desactiva Config Server, Eureka y las rutas para que la prueba <b>no dependa de
 * infraestructura externa</b> (sin red, sin services registrados). Solo verifica que el
 * contexto de Spring arranca sin errores.</p>
 */
@SpringBootTest
@TestPropertySource(properties = {
        "server.port=0",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.gateway.routes="
})
class GatewayServerApplicationTest {

    /**
     * Sanity check: el ApplicationContext debe cargarse correctamente.
     */
    @Test
    void contextLoads() {
        // Sin aserciones: si el contexto no arranca, la prueba falla.
    }
}
