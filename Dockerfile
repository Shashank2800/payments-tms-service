FROM openjdk:21-jdk-slim

WORKDIR /app

COPY target/inapay-gtms-0.0.1-SNAPSHOT.jar /app/ina-gtms-0.0.1-SNAPSHOT.jar

EXPOSE 8804

ENTRYPOINT ["java", "-jar", "/app/inapay-gtms-0.0.1-SNAPSHOT.jar"]