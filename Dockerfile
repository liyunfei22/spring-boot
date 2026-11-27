# =============================================================================
# shop 多阶段构建：build 阶段用 maven 镜像打包，runtime 阶段只带 JRE，镜像更小
# =============================================================================
# ---- 阶段 1：构建 ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# 先只拷 pom，利用 Docker 层缓存：依赖没变时不用重新拉包
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- 阶段 2：运行 ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/shop.jar app.jar
EXPOSE 8090 8091
ENV JAVA_OPTS=""
# profile 由 compose 用 SPRING_PROFILES_ACTIVE=docker 注入，这里保持通用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]