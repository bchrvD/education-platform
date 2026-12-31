FROM eclipse-temurin:25-jdk-jammy AS build

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
COPY src ./src

RUN sed -i 's/\r$//' gradlew \
    && sh ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre-jammy AS runtime

WORKDIR /app

RUN groupadd --system assessment \
    && useradd --system --gid assessment --no-create-home assessment

COPY --from=build --chown=assessment:assessment /workspace/build/libs/assessment-service.jar app.jar

ENV SERVER_PORT=8080

USER assessment

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
