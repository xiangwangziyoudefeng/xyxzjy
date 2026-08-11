FROM maven:3.9.16-eclipse-temurin-17-noble AS builder
WORKDIR /workspace
COPY backend/pom.xml backend/pom.xml
RUN mvn -f backend/pom.xml -B -ntp dependency:go-offline
COPY backend/src backend/src
RUN mvn -f backend/pom.xml -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system campus \
    && useradd --system --gid campus --home-dir /app --shell /usr/sbin/nologin campus
WORKDIR /app
COPY --from=builder /workspace/backend/target/campus-market-backend-*.jar app.jar
USER campus
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -Dfile.encoding=UTF-8 -Djava.security.egd=file:/dev/./urandom"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
