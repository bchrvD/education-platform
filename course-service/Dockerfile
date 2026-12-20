FROM eclipse-temurin:25-jdk-jammy AS build

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
COPY src ./src

RUN sed -i 's/\r$//' gradlew \
    && sh ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre-jammy AS runtime

WORKDIR /app

RUN groupadd --system course \
    && useradd --system --gid course --no-create-home course

COPY --from=build --chown=course:course /workspace/build/libs/course-service.jar app.jar

ENV SERVER_PORT=8080

USER course

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
