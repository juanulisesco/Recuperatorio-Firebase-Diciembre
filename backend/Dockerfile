# syntax=docker/dockerfile:1

# Etapa de compilación: JDK 21 + Maven Wrapper.
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && (./mvnw -B -q dependency:go-offline || true)
COPY src/ src/
RUN ./mvnw -B -q -DskipTests package && cp target/ulicut-*.jar app.jar

# Etapa final: solo el JRE y el jar, sin herramientas de compilación ni código fuente.
FROM eclipse-temurin:21-jre-alpine AS ejecucion
ARG VERSION=desconocida
ENV ULICUT_VERSION=${VERSION} \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
RUN addgroup -S ulicut && adduser -S ulicut -G ulicut
WORKDIR /app
COPY --from=compilacion /app/app.jar app.jar
USER ulicut
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -q --spider http://localhost:8080/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
