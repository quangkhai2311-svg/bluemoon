FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache tzdata && addgroup -S bluemoon && adduser -S bluemoon -G bluemoon
ENV TZ=Asia/Ho_Chi_Minh
COPY --from=build /app/target/bluemoon-*.jar app.jar
USER bluemoon
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=Asia/Ho_Chi_Minh", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
