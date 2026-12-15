# Imagen de la API de UTN Opina (diagrama de despliegue: contenedor "api", Java 21 Eclipse Temurin, puerto 8080).
# Compilación en dos etapas: el JDK compila el jar con el Maven Wrapper del proyecto y la imagen final solo lleva el JRE.
# Variantes Alpine de Temurin: la misma JVM con imágenes más livianas.
FROM eclipse-temurin:21-jdk-alpine AS compilacion
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn/wrapper/maven-wrapper.properties .mvn/wrapper/
# Las dependencias quedan en su propia capa: si solo cambia el código, no se vuelven a descargar.
RUN ./mvnw -q -B dependency:go-offline
COPY src ./src
# Las pruebas se corren aparte (./mvnw test); acá solo se arma el artefacto.
RUN ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ENV TZ=America/Argentina/Buenos_Aires
RUN apk add --no-cache tzdata && addgroup -S utnopina && adduser -S -G utnopina -H utnopina
COPY --from=compilacion /app/target/utn-opina-api.jar utn-opina-api.jar
USER utnopina
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "utn-opina-api.jar"]
