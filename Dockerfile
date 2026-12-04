# ---------- 构建阶段：编译打包 ----------
FROM maven:3.9-amazoncorretto-21 AS build
WORKDIR /build

# 只复制必要的源代码和配置文件（.dockerignore 会排除本地配置文件、构建产物等）
COPY pom.xml .
COPY src ./src

# 使用 Maven 执行打包
RUN mvn -B clean package -DskipTests

# ---------- 运行阶段：只保留 JRE 和 jar 包 ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# 工具生成的文件（PDF 等）写入 /app/tmp，并以非 root 用户运行
RUN mkdir -p /app/tmp \
    && groupadd -r app -g 10001 \
    && useradd -r -u 10001 -g app app \
    && chown -R app:app /app
COPY --from=build --chown=app:app /build/target/anti-fraud-ai-agent-0.0.1-SNAPSHOT.jar /app/app.jar

USER app

# 暴露应用端口
EXPOSE 8123

# 使用生产环境配置启动应用
ENTRYPOINT ["java", "-jar", "/app/app.jar", "--spring.profiles.active=prod"]
