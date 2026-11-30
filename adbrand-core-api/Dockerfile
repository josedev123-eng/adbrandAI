# Imagen de Spring Boot para Render (plan gratis, 512 MB de memoria).
# 1) Compila el .jar con Maven (sin correr las pruebas: se corren en GitHub Actions).
FROM maven:3.9-eclipse-temurin-17 AS compilar
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# 2) Solo el .jar sobre un Java liviano.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=compilar /app/target/*.jar app.jar
# Memoria ajustada a 512 MB: un recolector simple y compilación rápida para que arranque antes.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
# Render entrega el puerto en la variable PORT (application.properties la usa).
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
