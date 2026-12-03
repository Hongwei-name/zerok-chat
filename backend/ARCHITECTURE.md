# Echo Backend Architecture Guide

This document describes the current Maven module layout under `backend/`. The
repository's parent artifact is `com.zerok.echo:echo-backend`; Java 21 and Spring
Boot 3.4.5 are managed by the parent POM. This repository is a compileable
starting skeleton: module boundaries and extension points are present, while
domain workflows, database mappings, token mechanics, MQ wiring, and Netty
channel lifecycle are intentionally not implemented.

## Module responsibilities

| Module | Responsibility | Main package |
| --- | --- | --- |
| `chat-common` | Shared response models, error handling, base entity, constants, enums, and utilities. Lowest project-module dependency layer. | `com.zerok.echo.common` |
| `chat-business-api` | Shared DTO, VO, event, and client contracts. Retains the existing REST health endpoint and its Spring Boot entry point; it does not depend on business implementation modules. | `com.zerok.echo.api` |
| `chat-auth` | Account authentication, token lifecycle contracts, and login context. | `com.zerok.echo.auth` |
| `chat-core-service` | User profiles, relations, conversations, and messages. | `com.zerok.echo.core` |
| `chat-im-gateway` | Long-connection session, protocol, heartbeat, and upstream/downstream routing extension points. | `com.zerok.echo.gateway` |
| `chat-media-service` | Media metadata, upload orchestration, and object-storage adapter boundary. | `com.zerok.echo.media` |
| `chat-push-service` | Device push-token records, offline event consumption boundary, and push channel adapters. | `com.zerok.echo.push` |
| `chat-admin-audit` | Admin endpoints, moderation service boundary, and operator audit records. | `com.zerok.echo.audit` |

`chat-business-api` includes Spring Web and Actuator for the existing API
process, but its only dependency on another project module is `chat-common`.
The contracts in this module are plain Java types; implementations belong in
the owning service modules or in a separately composed application.

## Dependency rules

Project-module dependencies are intentionally one-way:

```text
chat-common
    ↑
chat-business-api
    ↑
chat-auth       chat-core-service       chat-im-gateway
chat-media-service       chat-push-service       chat-admin-audit
```

Each business module may depend on `chat-common` and `chat-business-api`, but
not on another business implementation module. `chat-common` must never depend
on `chat-business-api` or a service module. Add or share cross-module contracts
in `chat-business-api` instead of importing another service's entity, mapper,
or implementation class. The Maven dependency versions are centrally managed
in `backend/pom.xml`; MyBatis-Plus uses the Spring Boot 3 starter at 3.5.12.

| Module | Project-module dependencies | Framework/infrastructure dependencies |
| --- | --- | --- |
| `chat-common` | — | Spring Web (exception advice) |
| `chat-business-api` | `chat-common` | Spring Web, Actuator |
| `chat-auth` | `chat-common`, `chat-business-api` | Spring Web, MyBatis-Plus, Redis, MySQL driver |
| `chat-core-service` | `chat-common`, `chat-business-api` | Spring Web, MyBatis-Plus, MySQL driver |
| `chat-im-gateway` | `chat-common`, `chat-business-api` | WebSocket, Actuator, Redis, Netty transport |
| `chat-media-service` | `chat-common`, `chat-business-api` | Spring Web, MyBatis-Plus, MySQL driver, MinIO client |
| `chat-push-service` | `chat-common`, `chat-business-api` | Spring Web, MyBatis-Plus, Redis, MySQL driver |
| `chat-admin-audit` | `chat-common`, `chat-business-api` | Spring Web, MyBatis-Plus, MySQL driver |

No broker client has been selected for the MQ extension points yet. Introduce
one only after choosing the deployment broker and event-delivery semantics.

## Source layout and ownership

Every module uses Maven's standard `src/main/java` and `src/main/resources`
layout. Add Java types under the owning module's root package:

- Shared response and persistence basics: `chat-common/.../common/core`,
  `common/web`, and `common/utils`.
- Cross-service contracts: `chat-business-api/.../api/dto`, `vo`, `event`, and
  `client`. Keep these types independent of implementation-module classes.
- Authentication: `auth/controller`, `service`, `security`, `domain/entity`,
  and `mapper`.
- Core domain: `core/controller`, `service/{user,relation,conversation,message}`,
  `domain/{entity,dto,vo}`, `mapper`, and `config`.
- IM gateway: `gateway/{netty,session,handler,protocol,mq}`.
- Media: `media/{controller,service,storage,domain/entity,mapper}`.
- Push: `push/{controller,service,channel,mq,domain/entity,mapper}`.
- Admin and audit: `audit/{controller,service,domain/entity,mapper}`.

Persistence entities and mappers are owned by their service. `BaseEntity` only
contains generic ID and timestamp fields; module-specific table mappings,
validation, and lifecycle rules stay in the module. The current entity table
names are scaffolding and must be reconciled with the database migrations
before enabling persistence.

Use `Result<T>` for API responses, `PageResult<T>` for paginated data,
`BizException` with an `ErrorCode` for expected application failures, and the
shared `GlobalExceptionHandler` for API exception translation. Never put secrets
or credentials in source-controlled configuration; use environment variables
or deployment secret stores.

## Adding a feature

1. Identify the owning service and keep its entities, mappers, business rules,
   and persistence changes inside that module.
2. Define only the data that must cross a module/process boundary in
   `chat-business-api` (`dto`, `vo`, `event`, or `client`). Depend on contracts,
   not another service's implementation.
3. Implement the owning module's service first, then its mapper/entity or
   adapter as needed, and finally expose it through a controller, gateway
   handler, or MQ consumer.
4. Add schema migrations and configuration for any persistence or middleware
   behavior. Keep defaults local-development-only and override them through
   environment variables.
5. Add focused tests for the new contract and behavior. Validate the complete
   reactor with `mvn -f backend/pom.xml verify` before merging.

## Build and run

Build all modules from the repository root:

```bash
mvn -f backend/pom.xml verify
```

Runnable modules have their own `@SpringBootApplication` entry point. The REST
health API is `chat-business-api`; its plain JAR remains the shared-contract
dependency, and the executable JAR is built with the `-exec.jar` classifier.
The WebSocket/Netty implementation remains a gateway skeleton and is not yet a
configured listening server. Modules that use MySQL/Redis expect a local
infrastructure instance or corresponding environment configuration.
