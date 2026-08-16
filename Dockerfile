# Imagen base: JRE 17 (Alpine, ligera).
FROM eclipse-temurin:17-jre-alpine

# Etiquetas informativas.
LABEL maintainer="BNK infra-builder"
LABEL description="Edge API Gateway (Spring Cloud Gateway / WebFlux) for the BNK microservices platform"

WORKDIR /app

# Copia el jar generado por `mvn package` (spring-boot-maven-plugin).
COPY target/*.jar app.jar

# El gateway escucha en 8080.
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
