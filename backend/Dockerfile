FROM gradle:5.2.1-jdk8 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon bootJar

FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=build /workspace/build/libs/feikong-api-1.0.0.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
