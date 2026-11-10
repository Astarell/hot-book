FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY . .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /workspace/eureka-server/target/eureka-server-1.0-SNAPSHOT.jar /app/eureka-server.jar
COPY --from=build /workspace/hotel-manager/target/hotel-manager-1.0-SNAPSHOT.jar /app/hotel-manager.jar
COPY --from=build /workspace/booking-manager/target/booking-manager-1.0-SNAPSHOT.jar /app/booking-manager.jar
COPY --from=build /workspace/api-gateway/target/api-gateway-1.0-SNAPSHOT.jar /app/api-gateway.jar

EXPOSE 8080 8081 8082 8761
