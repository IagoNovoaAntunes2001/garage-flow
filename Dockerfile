FROM --platform=$BUILDPLATFORM gradle:8.14.3-jdk17@sha256:ce50078d456e497bc86b76d386503e84aa45416d85069ad66bc072bf07566b25 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon bootJar

FROM eclipse-temurin:17-jre-alpine@sha256:2b4113ae80e31f103b284dd3bc3e008add670cf8555417b5b289fa1128f2f0a3
RUN apk upgrade --no-cache && addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY certs/global-bundle.pem /opt/garage-flow/certs/global-bundle.pem
COPY --from=build /workspace/build/libs/*.jar /app/garage-flow.jar
USER app
EXPOSE 8080
EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --retries=5 CMD wget -qO- http://localhost:8081/actuator/health || exit 1
ENTRYPOINT ["java","-jar","/app/garage-flow.jar"]
