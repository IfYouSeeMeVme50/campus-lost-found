FROM maven:3.9-eclipse-temurin-17 AS build
# 可选 Maven 镜像源（留空则使用 Maven Central，由 deploy/docker-compose.yml 传入）
ARG MAVEN_MIRROR=""
WORKDIR /app
COPY pom.xml .
RUN if [ -n "$MAVEN_MIRROR" ]; then \
      mkdir -p /root/.m2 && \
      printf '<settings><mirrors><mirror><id>build-mirror</id><mirrorOf>central</mirrorOf><url>%s</url></mirror></mirrors></settings>' "$MAVEN_MIRROR" > /root/.m2/settings.xml; \
    fi && \
    mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms128m -Xmx320m"
COPY --from=build /app/target/lostfound-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
