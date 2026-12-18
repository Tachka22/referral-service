FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml ./
RUN mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY src ./src

RUN mvn --batch-mode --no-transfer-progress package -DskipTests \
    org.apache.maven.plugins:maven-dependency-plugin:3.7.1:copy-dependencies \
    -DincludeScope=runtime -DoutputDirectory=target/dependency

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /workspace/target/classes ./classes
COPY --from=build /workspace/target/dependency ./lib

EXPOSE 8080
ENTRYPOINT ["java", "-cp", "classes:lib/*", "ru.hackathon.Main"]
