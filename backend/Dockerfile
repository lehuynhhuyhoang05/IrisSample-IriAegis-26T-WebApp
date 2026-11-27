FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home iriaegis
WORKDIR /app
COPY --from=build /src/target/iriaegis-backend-*.jar app.jar
USER iriaegis
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
