# Echo 后端架构指南

本文档描述 `backend/` 目录下当前的 Maven 模块结构。仓库的父构件为 `com.zerok.echo:echo-backend`；父 POM 统一管理 Java 21 与 Spring Boot 3.4.5。
本仓库是一套**可编译的起步脚手架**：已划分模块边界与扩展点。`chat-auth` 已实现账号密码登录、短期签名 access token、设备级 refresh token 轮换和退出吊销；其他领域业务流程、完整的用户注册/找回流程、MQ 接入和 Netty 通道生命周期仍未实现。

## 模块职责

| 模块 | 职责 | 主包路径 |
| --- | --- | --- |
| `chat-common` | 通用响应模型、异常处理、基础实体、常量、枚举与工具类。项目最底层依赖模块。 | `com.zerok.echo.common` |
| `chat-business-api` | 通用 DTO、VO、事件、客户端接口契约。保留现有的 REST 健康检测端点及 Spring Boot 入口；**不依赖业务实现模块**。 | `com.zerok.echo.api` |
| `chat-auth` | 账号认证、令牌生命周期契约、登录上下文。 | `com.zerok.echo.auth` |
| `chat-core-service` | 用户资料、好友关系、会话与消息。 | `com.zerok.echo.core` |
| `chat-im-gateway` | 长连接会话、通信协议、心跳、上下游路由扩展点。 | `com.zerok.echo.gateway` |
| `chat-media-service` | 媒体元数据、上传编排、对象存储适配器边界。 | `com.zerok.echo.media` |
| `chat-push-service` | 设备推送令牌记录、离线事件消费边界、推送渠道适配器。 | `com.zerok.echo.push` |
| `chat-admin-audit` | 管理员接口、内容审核服务边界、操作员审计记录。 | `com.zerok.echo.audit` |

`chat-business-api` 引入 Spring Web 和 Actuator 用于现有 API 服务，该模块**仅依赖 chat-common**。本模块中的契约类均为纯 Java 对象；具体实现代码放在所属业务模块，或是单独组装的应用中。

## 依赖规则

项目模块之间**单向依赖**，依赖关系如下：

```
chat-common
    ↑
chat-business-api
    ↑
chat-auth
chat-core-service
chat-im-gateway
chat-media-service
chat-push-service
chat-admin-audit
```

各业务模块可以依赖 `chat-common` 和 `chat-business-api`，**禁止依赖其他业务实现模块**。
`chat-common` 绝对不能依赖 `chat-business-api` 或任意业务服务模块。
跨模块共享契约统一放到 `chat-business-api`，不要直接引入其他服务的实体、Mapper 或实现类。
Maven 依赖版本在 `backend/pom.xml` 统一管理；MyBatis-Plus 使用 Spring Boot3 Starter，版本 3.5.12。

## 编码规范

全模块默认使用 Lombok，版本由父 POM 统一管理。DTO、VO、事件、实体及配置/服务类按需使用 Lombok 注解减少样板代码，禁止手写常规 getter/setter。实体继承 `BaseEntity` 等父类时，使用 `@EqualsAndHashCode(callSuper = true)` 明确纳入父类字段；日志字段统一使用 `@Slf4j`。

| 模块 | 项目内部依赖 | 框架/中间件依赖 |
| --- | --- | --- |
| `chat-common` | 无 | Spring Web（全局异常处理） |
| `chat-business-api` | `chat-common` | Spring Web、Actuator |
| `chat-auth` | `chat-common`、`chat-business-api` | Spring Web、MyBatis-Plus、Redis、MySQL驱动 |
| `chat-core-service` | `chat-common`、`chat-business-api` | Spring Web、MyBatis-Plus、MySQL驱动 |
| `chat-im-gateway` | `chat-common`、`chat-business-api` | WebSocket、Actuator、Redis、Netty 传输 |
| `chat-media-service` | `chat-common`、`chat-business-api` | Spring Web、MyBatis-Plus、MySQL驱动、MinIO客户端 |
| `chat-push-service` | `chat-common`、`chat-business-api` | Spring Web、MyBatis-Plus、Redis、MySQL驱动 |
| `chat-admin-audit` | `chat-common`、`chat-business-api` | Spring Web、MyBatis-Plus、MySQL驱动 |

MQ 扩展点暂未选定消息中间件客户端；需要先确定部署使用的 Broker 和事件投递语义，再引入对应的客户端。

## 源码目录结构与归属

所有模块均采用 Maven 标准 `src/main/java` 和 `src/main/resources` 目录结构。Java 代码放在模块的根包下：

- 通用响应与持久化基础类：`chat-common/.../common/core`、`common/web`、`common/utils`
- 跨服务契约：`chat-business-api/.../api/dto`、`vo`、`event`、`client`。**这些类型不能依赖实现模块的代码**
- 认证模块：`auth/controller`、`service`、`security`、`domain/entity`、`mapper`
- 核心领域：`core/controller`、`service/{user,relation,conversation,message}`、`domain/{entity,dto,vo}`、`mapper`、`config`
- IM网关：`gateway/{netty,session,handler,protocol,mq}`
- 媒体服务：`media/{controller,service,storage,domain/entity,mapper}`
- 推送服务：`push/{controller,service,channel,mq,domain/entity,mapper}`
- 管理与审计：`audit/{controller,service,domain/entity,mapper}`

持久化实体和 Mapper 归属于对应业务模块。`BaseEntity` 仅包含通用ID和时间戳字段；模块专属的表映射、数据校验、生命周期规则保留在对应模块内。当前实体的表名仅为脚手架占位，开启持久化前必须和数据库迁移脚本对齐。

API 返回统一使用 `Result<T>`，分页数据使用 `PageResult<T>`；业务预期异常使用 `BizException` + `ErrorCode`；全局异常转换使用公共的 `GlobalExceptionHandler`。
**不要把密钥、凭证提交到版本控制的配置文件**，使用环境变量或部署侧密钥仓库。

## 新增功能开发流程

1. 确定归属服务模块，实体、Mapper、业务规则、持久化变更都放在该模块内。
2. 只有跨模块/跨进程需要传输的数据，才在 `chat-business-api` 定义（dto、vo、event、client）。**依赖契约，而不是其他服务的实现代码**。
3. 先实现所属模块的业务逻辑，按需编写 Mapper/实体或适配器，最后通过 Controller、网关处理器或MQ消费者对外暴露能力。
4. 新增持久化或中间件相关逻辑时，同步增加数据库迁移脚本与配置。默认配置仅用于本地开发，生产通过环境变量覆盖。
5. 为新增契约和业务逻辑编写针对性测试。合并代码前，执行 `mvn -f backend/pom.xml verify` 完成全链路校验。

## 构建与运行

在仓库根目录构建全部模块：

```
mvn -f backend/pom.xml verify
```

可独立运行的模块自带 `@SpringBootApplication` 启动入口。REST健康检测API位于 `chat-business-api`；该模块普通Jar包作为契约依赖，可执行Jar使用 `-exec.jar` 分类器打包。
`chat-auth` 提供 `/api/v1/auth/login`、`/refresh` 和 `/logout`；`chat-core-service` 对 `/api/v1/**` 强制校验 Bearer token，并通过 Redis 校验设备会话。两个模块必须配置相同的 `AUTH_ACCESS_TOKEN_SECRET` 并连接同一个 Redis 实例。
WebSocket/Netty 目前仅为网关脚手架，尚未配置成可监听服务。使用 MySQL/Redis 的模块需要本地部署对应中间件实例，或者配置相应环境变量。
