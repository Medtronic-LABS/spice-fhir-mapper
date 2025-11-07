FROM eclipse-temurin:21-jdk-jammy
ADD target/*.jar fhir-mapper
ENTRYPOINT ["java", "-jar","fhir-mapper"]
EXPOSE 80
