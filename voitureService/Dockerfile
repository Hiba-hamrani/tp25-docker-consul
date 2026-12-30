# Étape 1 : "builder" -> compile le projet avec Maven
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY ./src ./src
COPY ./pom.xml .
RUN mvn clean package -DskipTests

# Étape 2 : "runtime" -> image Java légère qui lance seulement le JAR
FROM eclipse-temurin:17-jre-jammy
VOLUME /tmp
COPY --from=builder /app/target/*.jar voiture-service.jar
ENTRYPOINT ["java","-jar","/voiture-service.jar"]
