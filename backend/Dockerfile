# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# Dependencies download on a cache mount; retry because a flaky resolver inside the build container fails the first try.
RUN --mount=type=cache,target=/root/.m2 \
    for i in 1 2 3 4; do sh mvnw -B -q -DskipTests -Dmaven.wagon.http.retryHandler.count=5 package && break; \
      [ "$i" = 4 ] && exit 1; echo "maven attempt $i failed, retrying" >&2; sleep 5; done \
 && java -Djarmode=tools -jar target/*.jar extract --layers --destination /extracted

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S lifelab && adduser -S lifelab -G lifelab
# Writable upload directory for STORAGE_TYPE=local; a named volume mounted here inherits this ownership.
RUN mkdir -p /data/uploads && chown lifelab:lifelab /data/uploads
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
USER lifelab
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75" SPRING_PROFILES_ACTIVE=prod
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "lifelab-backend-0.1.0-SNAPSHOT.jar"]
