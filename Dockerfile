# Live demo image: runs with the "demo" profile (in-memory database, sample data)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/issueflow-*.jar app.jar
RUN useradd --system app
USER app
ENV SPRING_PROFILES_ACTIVE=demo PORT=8080
EXPOSE 8080
CMD ["java", "-XX:MaxRAMPercentage=65", "-jar", "app.jar"]
