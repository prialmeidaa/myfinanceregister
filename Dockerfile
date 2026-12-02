FROM gradle:9.6.0-jdk21 AS build

WORKDIR /workspace
COPY . .
RUN gradle --no-daemon bootJar \
    && cp "$(find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' -print -quit)" build/libs/app.jar

FROM eclipse-temurin:21-jre

WORKDIR /app
RUN groupadd --system app \
    && useradd --system --uid 10001 --gid app --home-dir /app app
COPY --from=build --chown=app:app /workspace/build/libs/app.jar /app/app.jar

USER app
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
