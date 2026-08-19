# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /build
COPY pom.xml .
COPY sumip-common sumip-common
COPY sumip-discovery sumip-discovery
COPY sumip-config sumip-config
COPY sumip-gateway sumip-gateway
COPY sumip-pedidos sumip-pedidos
COPY sumip-contabilidad sumip-contabilidad
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl ${MODULE} -am -DskipTests package

FROM eclipse-temurin:21-jre AS run
ARG MODULE
WORKDIR /app
COPY --from=build /build/${MODULE}/target/${MODULE}-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
