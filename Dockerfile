# Imagen del microservicio yanki-service
# Requiere el jar construido antes: mvn clean package -DskipTests
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
