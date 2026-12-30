FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:25-jre
ENV SPRING_PROFILES_ACTIVE=prod
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core
COPY --from=build /build/target/salon-1.0.jar /app.jar
COPY LICENSE-Noto.txt /LICENSE-Noto.txt
USER 10001
ENTRYPOINT ["java","-jar","/app.jar"]
