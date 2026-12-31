FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle/wrapper/ gradle/wrapper/
COPY src/main/ src/main/
RUN sed -i 's/\r$//' gradlew && sh gradlew --no-daemon bootJar

FROM eclipse-temurin:17-jre-jammy
WORKDIR /srv

ARG GIT_SHA=dev
ENV GIT_SHA=${GIT_SHA} \
    TZ=Asia/Seoul \
    REQUIRE_DATABASE_URL=1 \
    DDL_AUTO=validate

COPY --from=build /workspace/build/libs/*.jar /srv/app.jar
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "/srv/app.jar"]
