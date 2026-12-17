ARG JAVA_VERSION=27

FROM eclipse-temurin:${JAVA_VERSION}-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY --chmod=755 mvnw pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -Dmaven.test.skip=true

FROM eclipse-temurin:${JAVA_VERSION}-jre
WORKDIR /app
RUN command -v curl >/dev/null \
    || (apt-get update \
        && apt-get install -y --no-install-recommends curl \
        && rm -rf /var/lib/apt/lists/*)
RUN useradd --system --no-create-home --shell /usr/sbin/nologin spring
COPY --from=build /workspace/target/*.jar app.jar
USER spring
EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]