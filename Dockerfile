FROM eclipse-temurin:21-jre-jammy
ARG GIT_SHA=unknown
LABEL org.opencontainers.image.revision=$GIT_SHA
ENV GIT_COMMIT=$GIT_SHA
ADD target/*.jar fhir-mapper
# JVM memory & failure-handling flags. Same rationale as fhir-server/Dockerfile:
#   - MaxRAMPercentage=75 lets the heap grow into the container memory budget instead of
#     defaulting to a tiny ~768 MiB heap and OOM-ing under concurrent FHIR bundle parsing.
#   - ExitOnOutOfMemoryError ensures Docker's restart policy gets a clean signal instead of a
#     zombie JVM that keeps serving OOMs to every thread (which is exactly what we observed:
#     20+ "java.lang.OutOfMemoryError: Java heap space" across parallel Tomcat threads while
#     the container kept running in a degraded state).
#   - HeapDumpOnOutOfMemoryError leaves a forensic artefact for any future OOM.
ENTRYPOINT ["java", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:InitialRAMPercentage=50.0", \
    "-XX:+ExitOnOutOfMemoryError", \
    "-XX:+HeapDumpOnOutOfMemoryError", \
    "-XX:HeapDumpPath=/tmp/fhir-mapper-oom.hprof", \
    "-jar", "fhir-mapper"]
EXPOSE 80
