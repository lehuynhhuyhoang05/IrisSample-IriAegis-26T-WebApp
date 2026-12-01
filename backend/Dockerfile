# syntax=docker/dockerfile:1.7
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src
ARG MAVEN_VERSION=3.9.12
ARG MAVEN_SHA256=305773a68d6ddfd413df58c82b3f8050e89778e777f3a745c8e5b8cbea4018ef
RUN apk add --no-cache curl unzip \
    && (curl -fsSL "https://maven-central.storage-download.googleapis.com/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip" -o /tmp/maven.zip \
        || curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.zip" -o /tmp/maven.zip) \
    && echo "${MAVEN_SHA256}  /tmp/maven.zip" | sha256sum -c - \
    && unzip -q /tmp/maven.zip -d /opt \
    && ln -s "/opt/apache-maven-${MAVEN_VERSION}/bin/mvn" /usr/local/bin/mvn \
    && rm /tmp/maven.zip \
    && printf '<settings><mirrors><mirror><id>google-maven-central</id><name>GCS Maven Central mirror</name><url>https://maven-central.storage-download.googleapis.com/maven2</url><mirrorOf>central</mirrorOf></mirror></mirrors></settings>\n' > /opt/maven-settings.xml
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn -s /opt/maven-settings.xml -B -q dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -s /opt/maven-settings.xml -B -q package -DskipTests

FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S iriaegis && adduser -S -G iriaegis iriaegis
WORKDIR /app
COPY --from=build /src/target/iriaegis-backend-*.jar app.jar
USER iriaegis
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
