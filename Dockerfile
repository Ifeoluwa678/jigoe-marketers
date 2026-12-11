# Build the jar
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# Run it
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Render provides PORT
CMD ["sh", "-c", "java -XX:MaxRAMPercentage=70 -jar app.jar --server.port=${PORT:-8080}"]
