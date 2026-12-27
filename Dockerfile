FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package && cp target/easyschedule-1.0.0.jar app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
# Memória ajustada para planos gratuitos (512 MB): heap limitada e GC leve.
ENV TZ=America/Sao_Paulo \
    APP_ALLOW_EPHEMERAL_DB=false \
    JAVA_OPTS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/app.jar app.jar
USER app
EXPOSE 8080
# PORT é definido pelo provedor (Render, Railway, Koyeb, Heroku...); padrão 8080 (Fly.io, Docker).
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar app.jar"]
