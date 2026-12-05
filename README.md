# 回声 Echo

回声是一个面向桌面和移动设备的即时通讯项目。仓库包含 Vue 前端、Spring Boot 后端和本地开发所需的数据库及基础设施配置，目前仍处于开发阶段，完整的聊天流程尚未接通。

## 项目结构

- `frontend/`：Vue 3、TypeScript 和 Vite 客户端
- `backend/`：Java 21 / Spring Boot 多模块服务，包含 REST API、WebSocket 网关、认证、核心业务、媒体、推送和审计模块
- `database/`：MySQL 初始 schema 和版本迁移
- `compose.yaml`：本地 MySQL、Redis 和 MinIO 服务
- `docs/`：[系统架构](./docs/architecture.md) 和 [应用设计](./docs/design.md)

## 本地开发

需要 Java 21、Maven 3.9+、Node.js 24+ 和 Docker Compose。

### 启动数据库和基础设施

在仓库根目录执行：

```bash
cp .env.example .env
```

在 `.env` 中设置 `MYSQL_USER`（使用普通用户，例如 `echo`）、`MYSQL_ROOT_PASSWORD`、`MYSQL_PASSWORD`、`REDIS_PASSWORD`、`MINIO_ROOT_USER` 和 `MINIO_ROOT_PASSWORD`，然后启动服务：

```bash
docker compose up -d
docker compose ps
```

首次创建数据库卷时，Compose 会自动导入 MySQL schema 和迁移。服务地址：

| 服务 | 地址 |
|---|---|
| MySQL | `127.0.0.1:3306`，数据库 `echo_chat` |
| Redis | `127.0.0.1:6379` |
| MinIO API | <http://127.0.0.1:9000> |
| MinIO Console | <http://127.0.0.1:9001> |

停止服务但保留数据可运行 `docker compose down`。删除本地数据卷则使用 `docker compose down -v`。

### 构建并启动后端

在仓库根目录构建：

```bash
mvn -f backend/pom.xml package
```

启动 REST API（需要先启动 Compose 服务）：

```bash
set -a
. ./.env
set +a
SPRING_DATASOURCE_USERNAME="$MYSQL_USER" \
SPRING_DATASOURCE_PASSWORD="$MYSQL_PASSWORD" \
java -jar backend/chat-business-api/target/chat-business-api-0.1.0-SNAPSHOT-exec.jar
```

REST API 健康检查：<http://localhost:8080/api/v1/health>

WebSocket 网关在另一个终端启动：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-im-gateway/target/chat-im-gateway-0.1.0-SNAPSHOT.jar
```

网关健康检查：<http://localhost:8081/actuator/health>

### 启动前端

```bash
cd frontend
npm install
npm run dev
```

打开 <http://localhost:5173>。

运行前端检查：

```bash
cd frontend
npm run build
npm test
```

### 在 Codespaces 中预览

Dev Container 会转发前端 `5173`、REST API `8080`、WebSocket 网关 `8081` 和 MinIO `9000–9001`。在 VS Code 的 **Ports** 面板复制前端转发地址即可用浏览器或手机访问。

这些转发端口设为 Public，知道链接的人都可以访问；请勿通过它们提供真实用户数据或生产凭据。MySQL 和 Redis 不会转发。
