# 回声 Echo

回声是一个面向桌面和移动设备的即时通讯项目。仓库包含 Vue 前端、Spring Boot 后端和本地开发所需的数据库及基础设施配置，目前仍处于开发阶段，完整的聊天流程尚未接通。

## 项目结构

- `frontend/`：Vue 3、TypeScript 和 Vite 客户端
- `backend/`：Java 21 / Spring Boot 多模块服务，包含 REST API、WebSocket 网关、认证、核心业务、媒体、推送和审计模块
- `database/`：MySQL 初始 schema 和版本迁移
- `compose.yaml`：本地 MySQL、Redis 和 MinIO 服务
- `docs/`：[系统架构](./docs/architecture.md) 和 [应用设计](./docs/design.md)

## 前端双端设计强制规范

回声同时面向移动设备和桌面设备。移动端与桌面端是两种独立的产品形态，必须分别设计和实现；本节是前端设计与验收要求，不得仅靠弹性布局或缩放来替代。

- 开始前端页面设计或修改前，必须明确目标端形态，并检查移动端和桌面端各自的布局、内容层级、导航方式与交互方式。
- 必须为移动端和桌面端提供独立的页面布局或视图组件。业务逻辑、状态和设计 Token 可以复用，但不能用同一套页面结构只调整宽度、间距、字号或排列顺序来冒充双端适配。
- CSS 媒体查询只用于优化各自端内的尺寸和细节，不得代替两端独立的布局设计。
- 使用项目现有的 `useDeviceShell()` 选择设备布局；当前移动端断点为视口宽度不超过 767px。调整断点时，必须同步更新统一设备判定和相应验收。
- 运行时只挂载当前端的页面布局。禁止同时渲染两套完整页面再用 `display: none` 隐藏其中一套。
- 移动端必须针对触控操作、窄屏纵向阅读和系统安全区设计；桌面端必须充分利用宽屏空间，避免将移动端单列内容简单拉宽。
- 验收至少覆盖 375px 移动端、767px/768px 断点两侧，以及 1024px 桌面端；确认两端分别呈现各自设计，且断点切换后没有内容溢出或交互失效。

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

首次创建数据库卷时，Compose 会自动导入 `database/init/001_schema.sql`。服务地址：

| 服务 | 地址 |
|---|---|
| MySQL | `127.0.0.1:3306`，数据库 `echo_chat` |
| Redis | `127.0.0.1:6379` |
| MinIO API | <http://127.0.0.1:9000> |
| MinIO Console | <http://127.0.0.1:9001> |

停止服务但保留数据可运行 `docker compose down`。删除本地数据卷则使用 `docker compose down -v`。
已有数据库卷不会自动重新导入结构；修改表结构后需重建卷或手工执行 `ALTER`，并把最终结构同步回 `database/init/001_schema.sql`，规则见 `database/README.md`。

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
java -jar backend/chat-business-api/target/chat-business-api-0.1.0-SNAPSHOT-exec.jar --spring.profiles.active=dev
```

REST API 健康检查：<http://localhost:2002/api/v1/health>

认证服务和核心服务分别监听 `2003` 和 `2004` 端口。它们必须使用同一个 `AUTH_ACCESS_TOKEN_SECRET`，并连接同一 Redis，以便核心服务验证设备会话是否仍有效：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-auth/target/chat-auth-0.1.0-SNAPSHOT.jar --spring.profiles.active=dev
```

另一个终端启动核心服务：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-core-service/target/chat-core-service-0.1.0-SNAPSHOT.jar --spring.profiles.active=dev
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

认证服务提供注册、登录、刷新和退出接口。注册使用 `POST /api/v1/auth/register`，需要 `account` 和至少 8 位的 `credential`；注册成功后使用登录接口创建会话。登录请求需要 `account`、`credential`、`deviceId`、`platform`，可选 `clientVersion`；refresh token 通过 HttpOnly、SameSite Cookie 返回并轮换。Access token 有效期默认 15 分钟。密码以 BCrypt 哈希存入 `user_account`。

管理 API 的 `/api/v1/admin/**` 路径要求有效的活跃登录会话及 `users.account_role = 'ADMIN'`。`GET /api/v1/admin/me` 可用于验证管理员访问。

### 接口文档与调试

后端使用 springdoc-openapi 2.8.9（Spring Boot 3.4.5）。文档仅包含 `/api/v1/**`。
默认同时关闭 Swagger UI 和 OpenAPI JSON/YAML；上述本地启动命令显式选择 `dev`，以启用文档。
`test` 也显式启用；`prod` 同时关闭页面和 JSON，即使与 `dev` 或 `test` 混用也保持关闭。
生产部署不要设置 `dev`/`test`，应选择 `--spring.profiles.active=prod`，不要用命令行或环境变量覆盖
`springdoc.api-docs.enabled=false`、`springdoc.swagger-ui.enabled=false`。
本地也可以用这两个开关显式关闭文档。

| HTTP 应用 | Swagger UI | OpenAPI JSON |
|---|---|---|
| REST API | <http://localhost:2002/swagger-ui.html> | <http://localhost:2002/v3/api-docs> |
| 认证服务 | <http://localhost:2003/swagger-ui.html> | <http://localhost:2003/v3/api-docs> |
| 核心服务 | <http://localhost:2004/swagger-ui.html> | <http://localhost:2004/v3/api-docs> |
| 管理审计 | <http://localhost:2001/swagger-ui.html> | <http://localhost:2001/v3/api-docs> |
| 媒体服务 | <http://localhost:2006/swagger-ui.html> | <http://localhost:2006/v3/api-docs> |
| 推送服务 | <http://localhost:2007/swagger-ui.html> | <http://localhost:2007/v3/api-docs> |

管理、媒体、推送独立启动时，同样在原来的 `java -jar` 命令末尾加 `--spring.profiles.active=dev`。
媒体和推送目前只有控制器骨架，文档只展示已有的 HTTP 接口。WebSocket 网关没有引入 springdoc。

在认证服务 Swagger UI 中调用注册/登录前，将文档页面的来源加入 `AUTH_ALLOWED_ORIGINS`，
例如本地设置为 `http://localhost:5173,http://localhost:2003`；端口转发时加入实际文档来源，
否则浏览器 POST 请求会被现有 Origin 校验拒绝。本地 HTTP 调试 Cookie 接口还需设置
`AUTH_REFRESH_COOKIE_SECURE=false`；生产环境保持 `true`。

在认证服务 Swagger UI 中调用注册/登录，取得响应中的 `accessToken`。打开核心服务 Swagger UI，
点击 **Authorize**，在 `bearerAuth` 输入框仅填 token 本身（不要加 `Bearer `），然后执行接口；
UI 会发送 `Authorization: Bearer <accessToken>`。核心文档以全局安全要求覆盖所有 `/api/v1/**`，
包括从 REST API 模块扫描到的健康接口；实际请求仍校验签名、有效期和 Redis 活跃设备会话。
管理员接口还要求 `ADMIN` 角色，使用 Apifox 等客户端时设置相同 Bearer 请求头。

在 Apifox 项目的“导入数据”中选择 OpenAPI/Swagger，通过对应服务的 `/v3/api-docs` URL 导入，
或下载 JSON 文件后导入；每个服务分别导入，并设置其实际服务地址。使用端口转发时将 `localhost`
替换为对应转发域名。核心服务导入后，在认证配置中填入登录获得的 Bearer token。
刷新/退出依赖认证服务的 HttpOnly Cookie，调试时需保留该服务返回的 Cookie。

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
