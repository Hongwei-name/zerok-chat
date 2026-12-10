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

在 `.env` 中设置 `MYSQL_USER`（使用普通用户，例如 `echo`）、`MYSQL_ROOT_PASSWORD`、`MYSQL_PASSWORD`、`REDIS_PASSWORD`、`MINIO_ROOT_USER` 和 `MINIO_ROOT_PASSWORD`。将 `AUTH_ACCESS_TOKEN_SECRET` 替换为至少 32 字节的随机密钥（例如使用 `openssl rand -base64 48` 生成），并将 `AUTH_ALLOWED_ORIGINS` 设置为前端来源；本地 HTTP 开发可将 `AUTH_REFRESH_COOKIE_SECURE` 设为 `false`，生产环境必须启用 HTTPS 并保持为 `true`。然后启动服务：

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
已有数据库卷不会自动执行新迁移；升级时需按顺序手动应用尚未执行的迁移，例如：`mysql -h 127.0.0.1 -u root -p echo_chat < database/migrations/V5_authentication.sql`，然后应用 `database/migrations/V6_user_roles.sql`。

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

REST API 健康检查：<http://localhost:2002/api/v1/health>

认证服务和核心服务分别监听 `2003` 和 `2004` 端口。它们必须使用同一个 `AUTH_ACCESS_TOKEN_SECRET`，并连接同一 Redis，以便核心服务验证设备会话是否仍有效：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-auth/target/chat-auth-0.1.0-SNAPSHOT.jar
```

另一个终端启动核心服务：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-core-service/target/chat-core-service-0.1.0-SNAPSHOT.jar
```

登录接口为 `POST http://localhost:2003/api/v1/auth/login`；核心服务的 `/api/v1/**` 请求必须带 `Authorization: Bearer <accessToken>`。通过 `AUTH_ALLOWED_ORIGINS` 配置允许的浏览器来源。退出登录会吊销该设备的 refresh token，并立即使其 access token 失效。

WebSocket 网关在另一个终端启动：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-im-gateway/target/chat-im-gateway-0.1.0-SNAPSHOT.jar
```

网关健康检查：<http://localhost:2005/actuator/health>

认证服务提供登录、刷新和退出接口。登录请求需要 `account`、`credential`、`deviceId`、`platform`，可选 `clientVersion`；refresh token 通过 HttpOnly、SameSite Cookie 返回并轮换。Access token 有效期默认 15 分钟。认证账户需关联 `users` 表中的用户记录，密码应以 BCrypt 哈希存入 `user_account`。目前未包含注册/找回密码接口，账户需要预先创建。

管理 API 的 `/api/v1/admin/**` 路径要求有效的活跃登录会话及 `users.account_role = 'ADMIN'`。`GET /api/v1/admin/me` 可用于验证管理员访问。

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

Dev Container 会转发前端 `5173`、REST API `2002`、认证服务 `2003`、核心服务 `2004`、WebSocket 网关 `2005` 和 MinIO `9000–9001`。在 VS Code 的 **Ports** 面板复制前端转发地址即可用浏览器或手机访问。

前端 `5173`、REST API `2002`、认证服务 `2003`、核心服务 `2004`、WebSocket 网关 `2005` 和 MinIO `9000–9001` 均配置为 Public。知道链接的人都可以访问这些端口，请勿用于真实用户数据或生产凭据。实际可见性以 VS Code 的 **Ports** 面板为准。MySQL 和 Redis 未列入 `forwardPorts`，但 VS Code 可能根据监听状态自动转发，应确认其保持 Private。
