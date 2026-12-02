# Build context is the repository root.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY lpu-internet-speed/pom.xml pom.xml
COPY lpu-internet-speed/src src
RUN mvn -q -DskipTests package

FROM tomcat:11.0.22-jdk21
ENV TZ=Asia/Manila
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /src/target/internet-speed.war /usr/local/tomcat/webapps/internet-speed.war
EXPOSE 8080
