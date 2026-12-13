# Son ficheros estáticos: basta el servidor web que trae el JDK. Se construye desde docker-compose.yml.
FROM eclipse-temurin:25
WORKDIR /app
COPY src .
CMD ["jwebserver", "-d", "/app", "-p", "7075"]
