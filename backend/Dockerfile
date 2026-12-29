# Etapa 1: Compilación con Maven y Java 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Etapa 2: Imagen liviana de ejecución
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN apk add --no-cache tzdata
ENV TZ=America/Guatemala

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=America/Guatemala", "-jar", "app.jar"]
