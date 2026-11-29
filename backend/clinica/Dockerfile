FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/clinica-1.0.0.jar /app/clinica.jar
USER 10001:10001
EXPOSE 8082
ENTRYPOINT ["java","-jar","/app/clinica.jar"]
