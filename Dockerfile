FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build

COPY pom.xml .
COPY account-service-domain/ account-service-domain/
COPY account-service-adapter/ account-service-adapter/
COPY account-service-delivery/ account-service-delivery/

RUN mvn -B -pl :account-service-delivery -am -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /build/account-service-delivery/target/account-service-delivery-0.0.1-SNAPSHOT.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]