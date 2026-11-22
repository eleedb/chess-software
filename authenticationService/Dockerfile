# Compila con Maven y ejecuta con un JRE ligero. Se construye desde docker-compose.yml.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package dependency:copy-dependencies -DoutputDirectory=target/lib -DincludeScope=runtime

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/target/lib ./lib
COPY --from=build /build/target/*.jar ./app.jar
ENV DATA_DIR=/data
CMD ["java", "-cp", "app.jar:lib/*", "software.ulpgc.authentication.infrastructure.Main"]
