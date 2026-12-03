# Stage 1: Build EventHive executable JAR with Java 25 and Maven 3.9
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Run with lightweight Java 25 JRE
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN mkdir -p /app/uploads/gallery /app/uploads/slides
COPY --from=build /app/target/eventhive-0.0.1-SNAPSHOT.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
