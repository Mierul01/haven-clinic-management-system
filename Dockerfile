# Build the jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# Run it
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN mkdir -p /data
COPY --from=build /src/target/*.jar app.jar
ENV PORT=10000 \
    SPRING_DATASOURCE_URL=jdbc:h2:file:/data/haven;DB_CLOSE_DELAY=-1 \
    SPRING_THYMELEAF_CACHE=true \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
