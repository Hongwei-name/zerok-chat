# database

`echo_chat` 数据库结构的唯一来源。目录下只有一个文件：`init/001_schema.sql`，包含全部 15 张表的结构，不含任何业务数据。

版本迁移脚本（原 `migrations/`）已废弃并移除，结构演进直接体现在 `init/001_schema.sql` 上。

## 强制同步规则

改动数据库结构时，必须在**同一次改动内**完成下面三项，缺一不可：

1. 更新 `init/001_schema.sql`，使其与改动后的真实结构一致。
2. 在本文件末尾的「变更记录」追加一行，写清改了哪些表、改了什么。
3. 如果改动影响字段语义，同步更新 `docs/design.md` 的数据表章节。

适用于所有结构变更：建表、删表、增删列、改列类型或长度、改默认值、加删索引、加删约束、改注释。

禁止的做法：

- 只改数据库、不改脚本。本地库与脚本一旦不一致，脚本就不再可信，其他人重建出的库会是错的。
- 只在对话里描述改动而不落盘。
- 把业务数据、测试数据、`INSERT` 语句写进脚本。脚本只描述结构。
- 直接把 `mysqldump` 的全量输出（含数据）覆盖进来。

## 如何应用

Compose 首次创建数据卷时自动导入，挂载点在 `compose.yaml` 中：

```yaml
- ./database/init/001_schema.sql:/docker-entrypoint-initdb.d/001_schema.sql:ro
```

手工导入（会先建 `echo_chat` 库）：

```bash
mysql -h 127.0.0.1 -u root -p < database/init/001_schema.sql
```

已有数据卷不会自动重新导入。改过结构后，要么重建卷（`docker compose down -v`，数据会丢），要么对现有库手工执行 `ALTER`，然后把最终结构同步回脚本。

## 如何重新导出结构

改表后用下面命令重新导出，只取结构：

```bash
mysqldump -h 127.0.0.1 -u root -p \
  --no-data --skip-add-drop-table --skip-add-locks --skip-triggers \
  --set-gtid-purged=OFF --default-character-set=utf8mb4 --skip-dump-date \
  --databases echo_chat > database/init/001_schema.sql
```

导出后必须处理两件事：脚本开头保留本文件顶部说明的注释头；换行符统一为 LF。

## 校验方式

怀疑脚本与本地库不一致时，导入一个临时库并逐表比对：

```bash
mysql -h 127.0.0.1 -u root -p -e "DROP DATABASE IF EXISTS echo_chat_schema_check; CREATE DATABASE echo_chat_schema_check CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
mysql -h 127.0.0.1 -u root -p echo_chat_schema_check < database/init/001_schema.sql
mysqldump -h 127.0.0.1 -u root -p --no-data echo_chat > /tmp/live.sql
mysqldump -h 127.0.0.1 -u root -p --no-data echo_chat_schema_check > /tmp/check.sql
diff /tmp/live.sql /tmp/check.sql
```

`diff` 无输出即一致。比对完成后删除临时库。

## 结构约定

- 字符集统一 `utf8mb4`，排序规则统一 `utf8mb4_0900_ai_ci`，引擎统一 InnoDB。
- 表之间刻意不加外键，便于后续按 `conv_id` 分库分表，历史设计如此，不要"顺手"补上。
- `schema_migrations` 表是历史上记录迁移版本的遗留物，已不驱动任何流程。保留它是因为它存在于当前结构；确认无任何引用后可以删除，删除时按上面的强制同步规则处理。
- 用户 ID、会话 ID、消息 ID 均为 `BIGINT UNSIGNED`；时间列统一 `DATETIME(3)`。

## 变更记录

| 日期 | 变更 | 涉及表 |
|---|---|---|
| 2026-12-12 | 合并原 `001_schema.sql` 与 V2/V3/V5/V6/V7 迁移为单一初始化脚本；`friendships` 增加 `low_remark`、`high_remark`；废弃并删除 `user_relations` | 全部 14 张表 |
| 2026-12-18 | 新增消息事件发件箱，保存待发布事件、失败尝试次数与投递时间，供 Redis 发布失败后补偿 | `message_outbox` |
