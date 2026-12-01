# --- Etapa 1: compilar el .jar con Maven ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# --- Etapa 2: imagen liviana solo con el JRE ---
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/Sys-Inventarios-0.0.1-SNAPSHOT.jar app.jar
# Render asigna el puerto en la variable PORT; en local se usa 9090
ENV JAVA_OPTS="-Xmx350m"
EXPOSE 9090
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar --server.port=${PORT:-9090}"]
