# 回声

「回声」是跨端即时通讯应用，仓库名为 `zerok-chat`。仓库现包含前后端可运行骨架和 MySQL 初始 schema；消息、鉴权、持久化等业务能力仍待实现。

## 文档

- [系统架构与技术栈](./docs/architecture.md)：分层架构、客户端/服务端技术栈、消息可靠性、多端同步与安全机制概览。
- [应用设计说明](./docs/design.md)：产品范围、桌面与移动端交互、数据流、协议/API 草案、存储、安全、测试和实施路线。

设计文档是目标方案，不代表相应功能已实现。协议字段、服务端选型及容量参数仍需在开发与专项评审中确认。

## 仓库结构

```text
.
├── backend/                  # Java 21 / Spring Boot 3 多模块后端
│   ├── chat-common/
│   ├── chat-auth/
│   ├── chat-core-service/
│   ├── chat-business-api/    # 无状态 REST API 启动模块
│   ├── chat-media-service/
│   ├── chat-push-service/
│   ├── chat-admin-audit/
│   └── chat-im-gateway/      # Spring Boot 启动模块
├── frontend/                 # Vue 3 + TypeScript + Vite
├── database/
│   ├── init/                 # MySQL V1 初始化 schema
│   └── migrations/           # V2/V3 版本迁移
├── compose.yaml              # MySQL、Redis、MinIO 本地开发服务
└── docs/                     # 架构与详细设计
```

## 项目目标

- 使用一套共享业务内核支持桌面 Web、移动 Web，并为后续 iOS/Android App 做准备。
- 桌面端采用三栏工作台；移动端采用三 Tab 根页面和全屏聊天页。
- 通过服务端权威状态、WebSocket 事件和本地缓存合并实现多设备状态同步。
- 以 `clientMsgId`、全局唯一 `msgId` 和会话内递增 `seq` 支持消息发送幂等、去重、排序与断线补拉。

## 目标技术方案

| 层级 | 方案 |
|---|---|
| 客户端 | Vue 3、TypeScript、Vite、Pinia、Vue I18n |
| 跨端与原生容器 | Capacitor 9；相机、键盘、状态栏、震动和推送插件 |
| 本地存储与列表 | Dexie/IndexedDB、Capacitor SQLite、TanStack Virtual |
| 样式与测试 | Tailwind CSS、CSS Variables、Vitest |
| 实时通信 | WebSocket；首帧 `AUTH` 鉴权，消息帧与错误码详见设计文档 |
| 服务端 | Java 21、Spring Boot 3；REST API 与 WebSocket 网关分进程部署 |
| 数据与基础设施 | MySQL、Redis、MinIO 或阿里云 OSS |

上述前端依赖已纳入 `frontend/package.json`。后端骨架已分别引入 JDBC/MySQL、Redis 和 MinIO 客户端依赖；领域业务与实际数据读写仍待实现。

## 架构原则

1. **共享内核、独立界面**：桌面与移动端共用状态、协议和业务逻辑，但各自采用独立 Shell；生产环境只挂载一个 Shell。
2. **服务端权威**：消息内容、消息序列、已读游标及会话状态以服务端为准；端侧缓存用于离线读取和状态合并。
3. **可靠消息流**：以客户端消息 ID 做幂等关联，以服务端消息 ID 去重，以会话序列排序及补拉。
4. **多端冲突保护**：已读游标只前进；远端草稿不静默覆盖本地活跃输入。
5. **平台能力隔离**：浏览器与原生能力通过适配层提供，业务逻辑避免直接依赖平台 API。
6. **安全默认**：WebSocket 连接先鉴权；令牌、日志、上传文件和用户内容按设计规范处理。

## 实施顺序

1. 定稿协议、消息状态机、序列与补拉规则。
2. 搭建客户端双壳和共享状态/存储接口，以及后端鉴权、会话和消息基础服务。
3. 实现本地缓存、离线恢复和多端同步。
4. 完善移动端原生适配、性能、测试、监控与安全合规。

## 开发环境

- Java 21+
- Maven 3.9+
- Node.js 24+ (Capacitor CLI 9)
- MySQL 8.0+（仅在需要初始化数据库时）
- Docker Engine + Docker Compose

## 启动本地基础设施

首次启动时，复制环境变量模板并替换所有密码占位值为独立的强密码：

```bash
cp .env.example .env
docker compose up -d
docker compose ps
```

服务仅绑定本机回环地址：

- MySQL：`127.0.0.1:3306`，数据库 `echo_chat`
- Redis：`127.0.0.1:6379`，使用 `.env` 中的密码
- MinIO API：<http://127.0.0.1:9000>
- MinIO Console：<http://127.0.0.1:9001>，账号密码见 `.env`

MySQL 首次创建数据卷时会按顺序执行 V1 初始化 schema 和 V2/V3 迁移。普通停止使用 `docker compose down`，会保留数据卷；`docker compose down -v` 会删除本地数据库、Redis 和对象存储数据。

> MinIO 使用 Bitnami Legacy 镜像，仅供本地开发验证；该镜像不适合作为生产部署来源。

## 手动初始化数据库

```bash
mysql -u root -p < database/init/001_schema.sql
mysql -u root -p echo_chat < database/migrations/V2__domain_support.sql
mysql -u root -p echo_chat < database/migrations/V3__message_reactions.sql
```

上述命令适用于手动初始化/迁移；V2 只应在 V1 schema 上执行一次，V3 只应在 V2 schema 上执行一次。REST API 已配置 JDBC/MySQL 连接，但尚无领域数据访问实现，也未接入 Flyway/ORM。

## 启动后端

```bash
mvn -f backend/pom.xml package
```

启动 REST API（需先启动 Compose 服务，并从本地 `.env` 加载数据库凭据）：

```bash
set -a
. ./.env
set +a
SPRING_DATASOURCE_USERNAME="$MYSQL_USER" \
SPRING_DATASOURCE_PASSWORD="$MYSQL_PASSWORD" \
java -jar backend/chat-business-api/target/chat-business-api-0.1.0-SNAPSHOT-exec.jar
```

REST 健康检查：<http://localhost:8080/api/v1/health>

WebSocket 网关独立运行于 `8081`：

```bash
set -a
. ./.env
set +a
java -jar backend/chat-im-gateway/target/chat-im-gateway-0.1.0-SNAPSHOT.jar
```

## 启动前端

```bash
cd frontend
npm install
npm run dev
```

### Codespaces 真机预览

`.devcontainer/devcontainer.json` 会转发前端 `5173`、REST `8080`、WebSocket 网关 `8081` 和 MinIO `9000–9001`；这些端口配置为 **Public**，持有转发链接的人无需登录即可访问。请勿在这些端口提供真实用户数据或生产凭据。MySQL `3306` 与 Redis `6379` 不转发。

保存 Dev Container 配置后，在 VS Code 的 **Ports** 面板检查端口状态和可见性；若尚未转发，执行 **Codespaces: Rebuild Container** 后再启动服务。前端运行后，在 Ports 面板复制 `5173` 的 Forwarded Address 链接，用手机浏览器打开。REST API、WebSocket 和 MinIO 端口也可在面板分别复制地址。

目前前端尚未接入 REST API 或 WebSocket，真机预览仅验证前端壳层可访问；API 与网关可独立检查健康状态，尚不能进行真实聊天。

前端构建与类型检查：

```bash
cd frontend
npm run build
```

前端单元测试：

```bash
cd frontend
npm test
```

## 当前实现边界

- 前端包含 Vue、Pinia、路由、Dexie、Capacitor 9 原生插件、TanStack Virtual、Tailwind 和 Vitest；消息/会话页面、SQLite 适配和原生平台工程仍待实现。
- 后端包含八个 Maven 模块，分离 REST API 与 WebSocket 网关；目前仅有 API 健康检查，WebSocket 协议和领域模块尚无业务实现。
- 数据库 V1–V3 schema 已覆盖消息核心、设备/推送、媒体扫描、关系、编辑/已读游标、回应与审计；尚未接入 Flyway/ORM 或实现领域数据访问。登录身份凭据、好友状态流转等细节仍需专项定稿。
