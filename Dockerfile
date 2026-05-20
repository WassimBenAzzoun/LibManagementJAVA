FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src

RUN chmod +x mvnw && ./mvnw -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/library-management-system-0.0.1-SNAPSHOT.jar app.jar

ENV DB_URL=jdbc:postgresql://postgres:5432/library_db
ENV DB_USERNAME=library_user
ENV DB_PASSWORD=library_pass
ENV APP_BOOK_COVERS_DIR=/app/uploads

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
