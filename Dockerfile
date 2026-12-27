FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
RUN sed -i 's/\r$//' gradlew && sh gradlew --no-daemon jar

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN mkdir data && chown 10001:10001 data
COPY --from=build /src/build/libs/link-shortener.jar app.jar
COPY config.properties .
USER 10001:10001
ENTRYPOINT ["java", "-cp", "app.jar", "com.linkshortener.Main"]
