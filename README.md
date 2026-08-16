# bnk-gateway-server

**Edge API Gateway** de la plataforma BNK — Parte II.

Construido sobre **Spring Cloud Gateway** (reactivo / WebFlux) con **Spring Cloud 2025.1.2**
y **Spring Boot 4.1.0** (Java 17). Es el único punto de entrada HTTP para los clientes
externos (Postman, apps) y enruta las peticiones hacia los microservicios de negocio.

## Responsabilidades

- **Routing por discovery** (`lb://<servicio>`) resuelto vía Eureka.
- **Resiliencia**: `CircuitBreaker` + `TimeLimiter` de Resilience4j con **timeout de 2s** por ruta.
- **Fallback global** (`/fallback`) que devuelve HTTP 503 cuando un servicio no responde a tiempo.
- Bootstrapping de configuración desde `bnk-config-server` (puerto 8888).

## Puerto

| Servicio          | Puerto |
|-------------------|--------|
| bnk-gateway-server | 8080   |

## Tabla de rutas

Las rutas se declaran en `bnk-config-repo/bnk-gateway-server.yml` (NO en código Java):

| Path predicate      | Backend (lb://)               | Servicio de negocio    |
|---------------------|-------------------------------|------------------------|
| `/clients/**`       | `lb://bnk-client-service`     | Client CRUD            |
| `/accounts/**`      | `lb://bnk-account-service`    | Accounts               |
| `/credits/**`       | `lb://bnk-credit-service`     | Credits                |
| `/creditcards/**`   | `lb://bnk-creditcard-service` | Credit cards           |
| `/transactions/**`  | `lb://bnk-transaction-service`| Transactions           |
| `/reports/**`       | `lb://bnk-report-service`     | Reports (CQRS read)    |

Cada ruta redirige a `forward:/fallback` cuando el CircuitBreaker se abre o se agota el timeout.

## Resilience4j (2s)

| Componente        | Parámetro                  | Valor  |
|-------------------|----------------------------|--------|
| TimeLimiter       | `timeout-duration`         | 2s     |
| CircuitBreaker    | `timeout-duration`         | 2s     |
| CircuitBreaker    | `slow-call-duration`       | 2s     |
| CircuitBreaker    | `wait-duration-in-open-state` | 5s  |

## Configuración

```yaml
spring:
  application:
    name: bnk-gateway-server
  config:
    import: "optional:configserver:http://localhost:8888"
  cloud:
    config:
      fail-fast: false
      profile: dev
```

La config real (rutas, Resilience4j, Eureka, actuator) es servida por Config Server desde
`bnk-config-repo/bnk-gateway-server.yml`. El import es `optional:` para que el gateway arranque
incluso si el Config Server no está disponible.

## Build & ejecución

```bash
# Compilar + empaquetar
mvn -q -B -DskipTests clean package

# Ejecutar tests
mvn -B test

# Ejecutar (requiere Config Server + Eureka levantados)
java -jar target/bnk-gateway-server-1.0.0.jar

# Docker
docker build -t bnk-gateway-server .
docker run -p 8080:8080 bnk-gateway-server
```

## Tests

| Clase | Tipo | Verifica |
|-------|------|----------|
| `GatewayServerApplicationTest` | `@SpringBootTest` | El contexto carga sin rutas/config externa |
| `FallbackControllerTest` | `@WebFluxTest` | `/fallback` → 503 + `{"status":503,"error":"Service unavailable","message":"Try again later"}` |
