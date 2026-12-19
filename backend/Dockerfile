FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace
COPY pom.xml .
COPY src src
RUN apt-get update && apt-get install -y maven && mvn -q -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd --system --uid 1001 estimateai
COPY --from=build /workspace/target/estimateai-backend-0.1.0-SNAPSHOT.jar app.jar
USER estimateai
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
