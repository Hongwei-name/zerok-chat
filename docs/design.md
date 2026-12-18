# 回声即时通讯应用设计文档

> 文档状态：评审修订稿 v0.4  
> 开发负责人：zerok（独立负责本项目全部开发工作）  
> 适用阶段：Web 双端骨架验证 → Capacitor 转 App  
> 技术基线：Vue 3 + TypeScript + Vite + Pinia + Spring Boot 3 + Java 21 + WebSocket + MySQL + Redis  
> 文档口径：本文为工程级可评审、可联调的设计基线；标注“待产品确认/后续专项”的内容不阻塞骨架开发，但进入对应专项前必须定稿。
> 架构概览：[系统架构与技术栈](./architecture.md)

## 版本记录

| 版本 | 日期 | 说明 | 负责人 |
|---|---|---|---|
| v0.1 | - | 初稿：双壳骨架、技术选型、目录结构 | zerok |
| v0.2 | - | 补齐后端、协议、缓存、安全、验收草案 | zerok |
| v0.3 | - | 合入复审结论：统一 ID/排序口径、修正双端并排、草稿冲突、鉴权与 CSRF、seq 空洞、幂等分片、补拉接口、路由矩阵、安全验收 | zerok |
| v0.4 | - | 按修订口径重写：收敛跨端共享语义、调试并排、Tab 定稿、断点矩阵、WS 首帧 AUTH、CSRF 范围、30002 语义、联动范围；补齐 U1–U12 与中等项 | zerok |

## 关键口径声明

1. **跨端共享**：同一运行实例内共享 Pinia 内存状态；跨设备、跨浏览器 Tab、Web 与 App 之间不共享内存，通过“服务端权威状态 + WebSocket 推送 + 本地缓存合并”同步。
2. **双端并排**：仅 `?debugDual=1` 或开发构建调试模式支持，使用独立 iframe/窗口/WebView 实例；常规/生产严格单壳挂载。
3. **ID 语义**：`msgId` 雪花 ID 全局唯一，用于去重、引用、深链定位；`seq` 会话内单调递增，用于展示排序、已读游标、补拉；禁止用雪花 ID 做会话内排序。
4. **移动 Tab**：本期固定 3 个核心 Tab：消息、通讯录、我的。
5. **跨端联动范围**：同步会话列表排序/摘要、未读数、已读游标、消息收发、撤回/编辑、在线状态；不强制切换另一端当前活跃会话。
6. **草稿冲突**：本地活跃输入或存在未保存修改时，始终保留本地草稿，仅提示“其他端草稿已更新”，不自动覆盖。
7. **WS 鉴权**：首选首帧 `AUTH` 携带 token，`Sec-WebSocket-Protocol` 备选；URL Query 仅兜底且日志严格脱敏。
8. **CSRF 范围**：Bearer 头部鉴权接口不强制 CSRF；仅 HttpOnly Cookie 承载 refreshToken/会话凭据的写/刷新接口启用 CSRF 防护。
9. **错误码 30002**：表示本地序列号不连续或版本不匹配，需增量/区间补拉；服务端内部号段/锁冲突不向客户端暴露底层细节。
10. **生产单壳**：严禁同一视口同时渲染两套完整 DOM 与双份虚拟列表/WebSocket 监听。

---

## 1. 背景与目标

本项目目标是在同一套消息与状态内核之上，实现：

1. **桌面端三栏工作台**：左侧导航、中间会话列表、右侧聊天主舞台，并支持按需展开详情抽屉。
2. **移动端原生单屏栈式体验**：一级 Tab 列表页 + 二级全屏聊天页，支持返回、软键盘适配、底部输入栏与扩展面板。
3. **跨端状态联动**：同一运行实例内共享 Pinia；多实例/多设备通过服务端权威状态 + WebSocket 推送 + 本地缓存合并同步。联动范围包括会话列表、最后消息、未读数、已读游标、消息收发、撤回/编辑与在线状态；**不强制切换另一端当前活跃会话**。
4. **后续平滑转 App**：Web 产物可通过 Capacitor 包装为 iOS / Android 应用，并接入原生推送、SQLite、键盘高度、状态栏、震动等能力。
5. **双壳物理隔离**：业务逻辑与实时引擎 100% 共享，桌面端与移动端视图彻底物理隔离，避免同时渲染两套 DOM。

---

## 2. 范围与非目标

### 2.1 本期范围

- 桌面端与移动端双壳骨架。
- 会话列表、聊天消息流、输入区、详情抽屉、移动端 Tab 根页面与聊天二级页。
- 消息发送、临时消息上屏、ACK 替换、失败重试、幂等与去重排序。
- 本地消息缓存、草稿保存、发送队列持久化与账号隔离。
- 跨端状态联动验证：同一实例视图切换无缝继承；多实例通过服务端广播同步。
- 支持单独查看 PC 骨架、Mobile 骨架；**双端并排对照仅限调试/验收模式**，通过 `?debugDual=1` 或开发构建菜单启用；生产环境单壳挂载。

### 2.2 非目标 / 待确认

- 完整音视频通话、朋友圈/动态、复杂群管理后台不在本文展开。
- 本文提供协议/API/表结构/权限模型的**草案基线**；详细字段定义、边界用例与最终定稿以专项附录或后续评审为准。
- 推送、内容审核、隐私合规、灰度发布与监控体系需补充专项设计；本文给出接口、顺序与验收基线。
- 是否引入独立“平板壳”待产品确认；若无独立平板壳，按附录 D 断点矩阵归属 DesktopShell 或 MobileShell。

---

## 3. 术语与 ID 规范

| 术语 | 说明 |
|---|---|
| Desktop Shell | 桌面端三栏工作台壳层 |
| Mobile Shell | 移动端单屏栈式壳层 |
| Core | 跨端共享内核，包含 socket、stores、storage、composables、platform |
| 双壳切换 | 根据设备特征动态挂载 DesktopShell 或 MobileShell |
| clientMsgId | 客户端生成的临时消息 ID，用于零延迟上屏、幂等重试与 ACK 映射 |
| msgId | 服务端生成的雪花 ID，全局唯一，用于去重、引用、深链定位 |
| seq | 会话内单调递增序列号，用于展示排序、已读游标、补拉与未读数推导 |

**强制规范**：

- `msgId`：雪花算法生成，全局唯一；不用于会话内排序。
- `seq`：每会话内单调递增，由服务端分配；展示顺序严格按 `seq` 升序，不依赖客户端系统时间。
- `clientMsgId`：格式 `cmsg_{deviceId}_{convId}_{epochMs}_{random6}`；同一发送者在同一会话内幂等，重试必须复用相同 `clientMsgId`。
- 客户端按 `msgId` 去重，按 `seq` 排序；已读游标、补拉区间、未读数均基于 `seq`。

---

## 4. 总体架构

```text
┌──────────────────────────────────────────────────────────────┐
│                         App.vue 根容器                        │
│        useDeviceShell() 动态挂载 DesktopShell / MobileShell   │
└──────────────────────────────┬───────────────────────────────┘
                               │
        ┌──────────────────────┴──────────────────────┐
        │                                             │
┌───────▼────────┐                           ┌────────▼────────┐
│ DesktopShell   │                           │  MobileShell    │
│ 三栏工作台      │                           │ 单屏栈式         │
└───────┬────────┘                           └────────┬────────┘
        │                                             │
        └──────────────────────┬──────────────────────┘
                               │
                    ┌──────────▼──────────┐
                    │      Core 共享内核    │
                    │ Pinia / Socket /     │
                    │ Storage / Composables│
                    │ Platform Adapter     │
                    └──────────┬──────────┘
                               │
                    ┌──────────▼──────────┐
                    │ 后端与实时通信服务    │
                    │ Spring Boot / WS /   │
                    │ Redis / MySQL / OSS  │
                    └─────────────────────┘
```

**核心原则**：

- 业务逻辑与实时引擎共享：会话、消息、发送状态、草稿、未读数统一进入 `core/`。
- 视图物理隔离：`shells/desktop` 与 `shells/mobile` 独立实现，不使用 `display:none` 同时渲染两套界面。
- 平台差异下沉：Web 与 App 能力通过 `platform` 适配层屏蔽。
- 设计 Token 统一：颜色、圆角、阴影、气泡主题、背景壁纸由 CSS Variables 统一管理。
- 服务端权威：消息正文、`msgId`、`seq`、会话最后消息、已读游标、撤回/编辑状态、群成员与权限以服务端为准。

---

## 5. 端形态骨架设计

### 5.1 桌面端骨架：Desktop Shell 三栏工作台

| 区域 | 槽位 | 职责 |
|---|---|---|
| Nav Rail | 左侧垂直导航 | 主模块切换、底部账户/设置槽位 |
| Session List | 中间会话列表 | 搜索框、新建按钮、滚动会话列表、选中态高亮、实时切换当前会话 |
| Chat Stage | 右侧主聊天舞台 | 顶部会话信息栏、中部滚动消息流、底部多行输入区 |
| Detail Drawer | 右侧按需展开抽屉 | 点击顶部详情槽位折叠/展开，不挤压主对话区域 |

桌面端要求：

- 多行输入框：Enter 发送、Shift+Enter 换行、截图粘贴。
- 消息悬停快捷操作条与右键菜单；`Esc` 按层级关闭；`Ctrl/Cmd+F` 会话内搜索需 `e.preventDefault()` 拦截浏览器默认查找。
- 详情抽屉展开不挤压主对话区域；宽度支持拖拽调节，展开/折叠与宽度持久化到本地存储。
- 桌面端默认挂载工作台；路由 `/chat`、`/chat/:convId`、`/contacts`、`/settings`。

### 5.2 移动端骨架：Mobile Shell 原生单屏栈式

#### 一级视图：Tab 根页面

- 全屏会话 / 通讯录 / 我的列表。
- 底部固定 **3 个核心 Tab**：消息、通讯录、我的；同一时间仅聚焦单一模块。若未来新增“发现/动态”第 4 个 Tab，需产品决策并同步目录、路由、状态与验收。
- 一级 Tab 路由：`/m/tabs/sessions`、`/m/tabs/contacts`、`/m/tabs/profile`；`TabRootView` 内使用 `<KeepAlive>` 保持滚动与局部状态。

#### 二级视图：聊天页栈式推入

- 点击列表项后整屏切入独立聊天页。
- 路由：`/m/chat/:convId`，支持 `?seq=` 或 `?msgId=` 深链定位。
- 顶部保留返回键与会话标题；底部为紧贴输入栏与扩展面板槽位；输入框与“+”面板互斥。
- 点击返回即退回一级列表；进入时同步推入浏览器历史，支持系统侧滑返回。
- BottomSheet/长按菜单等浮层优先响应返回关闭，再退出页面。

### 5.3 跨端同步验证

- 同一运行实例内：DesktopShell 与 MobileShell 切换共享 Pinia，当前会话与草稿无缝继承。
- 多实例/多设备：通过服务端权威状态 + WebSocket 推送 + 本地缓存合并同步；任一端发送消息或切换会话，另一端同步会话列表、最后消息、未读数、已读游标、撤回/编辑与在线状态，**不强制切换另一端当前活跃会话**。
- 支持单独查看 PC 骨架、Mobile 骨架；双端并排对照仅调试模式启用，使用两个独立 iframe 或独立窗口/WebView 实例，各自维护 Pinia 与 WebSocket，通过服务端广播实现联动，避免单页 DOM 膨胀与状态污染。

---

## 6. 技术选型

### 6.1 前端核心

| 类别 | 选型 | 说明 |
|---|---|---|
| 框架与语言 | Vue 3 + TypeScript + Vite | 与现有 Vue 技术栈衔接，构建速度与 TS 类型推导友好 |
| 跨端打包底座 | Capacitor | 将 Web 产物包装为 iOS / Android，提供推送、SQLite、键盘高度、状态栏、震动等原生能力 |
| 状态管理 | Pinia | 管理活跃会话、未读数、在线状态、UI 壳层状态 |
| 本地缓存 | Dexie.js / Capacitor SQLite | Web 端 IndexedDB，App 端 SQLite；统一 StorageAdapter 持久化历史消息、草稿与发送队列 |
| UI 样式 | Tailwind CSS + CSS Variables | 设计 Token 统一，桌面壳与移动壳共用 |
| 虚拟滚动 | TanStack Virtual | 处理长消息流与长会话列表，目标低端手机 WebView 60fps |
| 设备检测 | `window.matchMedia` + 触控/UA 特征 | 封装 `useDeviceShell()`，根路由分发双壳 |

### 6.2 后端与实时通信

| 类别 | 选型 | 说明 |
|---|---|---|
| 核心业务服务 | Java 21 + Spring Boot 3.x | 认证、好友/群组关系、会话列表、历史消息漫游分页 |
| 实时消息网关 | Netty WebSocket 或 Spring WebSocket + STOMP | 万级并发以内可先用 Spring WebSocket；大规模连接与心跳保活考虑 Netty 自定义协议 |
| 消息总线与状态 | Redis | 在线状态、WS 节点路由映射、未读数加速计数、Pub/Sub 跨节点广播、幂等短中期键 |
| 关系与消息存储 | MySQL 8.0 | 用户、好友/群关系、会话元数据、消息主表；按 conv_id 分表/分区；雪花 msgId；会话内 seq 单独分配 |
| 文件存储 | MinIO / 阿里云 OSS | 图片、语音、视频、文件、聊天背景壁纸；预签名 URL 直传；扫描状态回调 |

---

## 7. 前端项目目录结构

```text
frontend/
├── package.json
├── index.html
├── vite.config.ts
├── capacitor.config.ts
├── src/
│   ├── App.vue
│   ├── main.ts
│   ├── i18n.ts
│   ├── router/index.ts
│   ├── design-tokens/tokens.css
│   ├── core/
│   │   ├── composables/useDeviceShell.ts
│   │   ├── protocol/types.ts
│   │   ├── stores/                 # useAuthStore / useChatStore / useMessageStore
│   │   ├── storage/                # ChatStorage + Dexie Web adapter
│   │   ├── platform/PlatformAdapter.ts
│   │   ├── socket/                 # 后续实现连接池、鉴权、心跳和重连
│   └── shells/
│       ├── ShellView.vue
│       ├── desktop/DesktopShell.vue
│       └── mobile/MobileShell.vue
```

当前代码已建立入口、路由、Pinia stores、协议类型、Dexie Web 存储适配器和桌面/移动端壳层；WebSocket、Capacitor SQLite 适配和具体业务视图仍待实现。依赖由 `frontend/package.json` 管理，原生平台工程需在具备对应 SDK 的环境中添加。

---

## 8. 关键状态与数据流

### 8.1 状态分层

| 层级 | 内容 | 位置 |
|---|---|---|
| 认证态 | 登录用户、Token、连接状态 | `useAuthStore` |
| 会话态 | 会话列表、当前会话、置顶、草稿、未读数 | `useChatStore` |
| 消息态 | 消息队列、发送中/失败、重试、已读回执 | `useMessageStore` |
| 本地缓存 | 历史消息、草稿、分页游标、发送队列 | `core/storage` |
| 实时连接 | WS 连接、心跳、重连、ACK、协议版本 | `core/socket` |
| 平台能力 | 通知、剪贴板、文件、相册、键盘、震动 | `core/platform` |

### 8.2 消息发送闭环

1. 用户点击发送。
2. 前端生成 `clientMsgId`，插入 Pinia 消息队列，状态“发送中”，零延迟上屏。
3. 通过 WebSocket 发送 `MSG_SEND`，启动 ACK 定时器（默认 5000ms）。
4. 后端落库并分配 `seq`，返回 `MSG_ACK`（含 `clientMsgId`、`msgId`、`seq`、`serverTime`）。
5. 前端按 `clientMsgId` 映射并静默替换本地临时消息状态与 `msgId/seq`；展示顺序按 `seq` 升序。
6. 超时未收到 ACK：自动重试最多 3 次（退避 1s/2s/4s），每次复用相同 `clientMsgId` 保证幂等。
7. 3 次重试仍失败或收到不可重试错误码（如禁言）：转为 `FAILED`，标红感叹号，支持手动重发或删除。
8. 客户端按 `msgId` 去重、按 `seq` 排序，不依赖客户端系统时间。

### 8.3 跨端同步与冲突策略

**状态归属**：

- 服务端权威：消息正文、`msgId`、`seq`、会话最后消息、已读游标、撤回/编辑状态、群成员与权限。
- 端侧本地态：草稿（可同步至服务端 `draft` 做跨端漫游）、发送中/失败队列、本地缓存游标、折叠/抽屉等纯 UI 状态。

**冲突解决**：

- 消息去重与排序：按 `clientMsgId` 映射本地乐观消息；收到 ACK 或广播后按 `msgId` 去重合并，按 `seq` 升序展示。
- 已读游标：单调递增合并，`newReadSeq = max(localReadSeq, remoteReadSeq, serverReadSeq)`，禁止因乱序包回退。
- 撤回/编辑：以服务端 `version` 或服务端 `updatedAt` 为准；本地正在编辑同一条消息时，收到服务端编辑推送标记“已被其他端更新”，冲突时服务端版本胜出；引用块显示“消息已撤回/已编辑”并可点击定位。
- 草稿冲突：记录 `draft` 与 `draftUpdatedAt`（以服务端返回时间为准），本地编辑标记 `isDirty` 与 `localDraftUpdatedAt`。输入框聚焦或 `isDirty === true` 且距上次按键 `< 3s` 视为本地活跃输入。**本地活跃输入/未保存修改时，始终保留本地草稿，仅在输入区上方显示“其他端有新草稿”，提供“采用远端草稿/保留当前输入”操作，不自动覆盖**；仅当本地无未保存修改且远端 `draftUpdatedAt` 更新时自动回填。草稿漫游默认开启，支持设置关闭云端同步。

### 8.4 未读数一致性规则

- 单会话未读数：仅统计**非本人发送**且 `seq > lastReadSeq` 的有效消息；已撤回消息不计入新增未读；本人发送消息默认推进本地 `lastReadSeq >= msg.seq`。
- 全局红点：采用**非免打扰未读消息总数**（设置/文档统一明确）。免打扰会话仍展示未读数或静音角标，但不计入全局红点。
- 用户打开会话或滚动到底部且窗口活跃聚焦时，推进 `lastReadSeq`，异步调用 `POST /read` 并发送 `READ_SYNC`。
- Redis 未读计数仅为加速缓存；客户端重连、切换账号或检测异常时，以 `conversation_members.last_read_seq` 与 `conversations.last_seq` 为准重算校准。

---

## 9. 关键落地机制

### 9.1 双壳切换机制

- `App.vue` 使用 `<component :is="isMobile ? MobileShell : DesktopShell" />`。
- 不使用 CSS `display:none` 同时渲染两套界面，避免双倍 DOM 与滚动监听拖慢移动端性能。
- 会话与消息数据位于 Pinia `core/stores`；PC 窗口跨断点切换时，当前会话与输入草稿无缝继承。
- 双端并排仅调试模式：`?debugDual=1` 或开发构建菜单；使用独立 iframe/窗口/WebView，各自独立 Pinia 与 WS；生产单壳。

### 9.2 路由栈与双壳 URL 重写

- 桌面：`/chat`、`/chat/:convId`、`/contacts`、`/settings`。
- 移动：一级 `/m/tabs/sessions|contacts|profile`；二级 `/m/chat/:convId?seq=|?msgId=`。
- PC 窗口缩窄进入 MobileShell：`/chat/:convId` → `replace('/m/chat/:convId')`；`/chat` → `replace('/m/tabs/sessions')`。
- 窄屏放大进入 DesktopShell：`/m/chat/:convId` → `replace('/chat/:convId')`；`/m/tabs/*` → `replace('/chat')`。
- 深链无本地缓存时调用 `GET /messages?aroundSeq=...` 拉取上下文并定位，再按需补拉。
- 一级 Tab 使用 keep-alive；聊天页独立栈式路由；返回 pop 回原 Tab 栈位置；浮层优先响应返回关闭。

### 9.3 软键盘与视口高度适配

- `ChatRoomPage` 外层容器不写死 `100vh`；使用 `100dvh` 配合 `window.visualViewport` 监听高度变化。
- 键盘弹起时自动将消息列表滚动到底部；输入框聚焦时将最新消息平滑滚入可视区。
- 输入栏与扩展面板紧贴可视区域底部；点击“+”面板收起软键盘，点击输入框收起“+”面板，二者互斥。
- 真机测试矩阵：iOS Safari、iOS WKWebView（Capacitor）、Android Chrome、Android System WebView/X5（Capacitor）；覆盖系统输入法与第三方输入法、表情面板与软键盘切换。

### 9.4 虚拟滚动与消息流

- 会话列表与消息流使用 TanStack Virtual。
- 按 `contentType` 提供初始 `estimateSize`；图片 `onload`、语音/视频元数据加载后调用 `measureElement`。
- 新消息自动触底；向上加载历史时记录锚点 `msgId` 与视口偏移，prepend 后补偿 `scrollTop`，防止跳动。
- 用户正在查看历史时收到新消息，不强行抢滚动条，显示“有 N 条新消息”悬浮按钮。
- 列表距底部 `<= 120px` 且处于底部附近时新消息自动触底，否则显示悬浮按钮。
- 低端机降级：检测低内存/低帧率时增大 `overscan` 或关闭复杂入场动画与毛玻璃叠加层。

### 9.5 平台适配层

统一 `PlatformAdapter` 接口：

```ts
interface PlatformAdapter {
  notify(title: string, body: string, payload?: Record<string, unknown>): Promise<'ok' | 'denied' | 'unsupported'>;
  copyToClipboard(text: string): Promise<void>;
  pickFiles(accept: string, multiple: boolean): Promise<File[]>;
  vibrate(style: 'light' | 'medium' | 'heavy'): Promise<void>;
  getSafeAreaInsets(): { top: number; bottom: number; left: number; right: number };
  onKeyboardChange(cb: (height: number) => void): () => void;
  onNetworkChange(cb: (online: boolean) => void): () => void;
}
```

- Web 端使用 Notification/Clipboard/`input[type=file]`；App 端调用 Capacitor 插件。
- 权限被拒返回明确状态码并引导系统设置；通知不可用时降级为应用内顶部横幅。
- 业务层不得直接依赖 `window` 或 Capacitor API。

### 9.6 桌面端与移动端交互细节

- 桌面：消息气泡悬停快捷操作条（引用、复制、撤回、表情回应）；右键菜单点击外部或 `Esc` 关闭；`Esc` 按层级关闭（先顶层菜单/弹窗，再右侧抽屉）；详情抽屉宽度持久化。
- 移动：长按气泡时手指移动超过 8px 取消长按并交还列表滚动；菜单弹出锁定背景滚动；兼容 `env(safe-area-inset-bottom)`；BottomSheet 支持遮罩点击、下滑拖拽、系统返回优先关闭浮层。
- 可访问性：新消息/未读变更通过 `aria-live="polite"` 适度播报，避免高频刷屏；抽屉/弹窗关闭后焦点归还触发元素；文案走 i18n，时间存 UTC、按本地时区格式化，预留 RTL。

---

## 10. 后端与存储设计

### 10.1 后端工程结构

```text
backend/
├── pom.xml                   # Maven reactor 与 Java 21 / Spring Boot 版本管理
├── chat-common/              # 通用响应体、错误码、ID/序列号、安全脱敏工具
├── chat-auth/                # 登录鉴权、Token、设备会话与权限校验
├── chat-core-service/        # 会话、消息、已读回执、撤回/编辑与群组
├── chat-business-api/        # 无状态 REST API 启动模块
├── chat-media-service/       # 预签名上传、媒体元信息与文件扫描
├── chat-push-service/        # 设备推送令牌、APNs/FCM/厂商推送
├── chat-admin-audit/         # 内容审核、审计日志、清理与归档任务
└── chat-im-gateway/          # 独立 WebSocket 网关启动模块
```

以上模块已建立 Maven 工程边界；`chat-business-api` 提供 REST 健康检查，`chat-im-gateway` 独立监听 WebSocket 网关端口；领域 API、WS 协议和服务实现仍待填充。

### 10.2 鉴权方式与统一错误码

**鉴权**：

- HTTP：`Authorization: Bearer <accessToken>`（短期 15~30 分钟）+ 轮换 `refreshToken`（HttpOnly Cookie 或 App 安全存储，支持设备维度吊销）。
- WebSocket：首选首帧 `AUTH` 携带 `accessToken`、`deviceId`、`platform`、`clientVersion`、`protocolVersion`；`Sec-WebSocket-Protocol` 可备选；URL Query 仅兜底且网关日志严格脱敏。绑定 `userId -> Set<deviceSession>`。
- CSRF：Bearer 头部鉴权接口不强制 CSRF；仅 HttpOnly Cookie 承载 refreshToken/会话凭据的写/刷新接口启用 CSRF 防护（SameSite + CSRF Token / Origin 校验）。

**错误码**：

| 区间 | 含义 | 示例 |
|---|---|---|
| 10xxx | 认证与令牌失效 | 10001 未登录；10002 Token 过期需刷新；10003 设备已被踢下线 |
| 20xxx | 权限与关系 | 20001 非群成员；20002 已被禁言；20003 无撤回/管理权限；20004 好友关系不存在/已拉黑 |
| 30xxx | 消息与会话状态 | 30001 重复消息幂等命中；30002 本地 seq 不连续/版本不匹配需补拉；30003 超过可编辑/撤回时限；30004 版本过期 |
| 40xxx | 参数、上传与风控 | 40001 非法文件类型；40002 超出大小限制；40003 内容审核拦截；40029 限流 |
| 50xxx | 网关/存储/下游异常 | 可重试；不向客户端暴露底层锁冲突细节 |

### 10.3 核心 REST API

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/auth/login` | 登录 |
| POST | `/api/v1/auth/refresh` | 刷新令牌 |
| POST | `/api/v1/auth/logout` | 登出并吊销设备会话 |
| GET | `/api/v1/conversations?cursor=&limit=20` | 会话列表（未读数、最后消息、草稿、免打扰） |
| GET | `/api/v1/conversations/{convId}/messages` | 历史/区间/定位补拉，参数见附录 B |
| POST | `/api/v1/conversations/{convId}/read` | 上报已读游标 `{"lastReadSeq":1024}` |
| POST | `/api/v1/messages/{msgId}/recall` | 撤回 |
| PATCH | `/api/v1/messages/{msgId}` | 编辑，携带 `expectedVersion` 或 `If-Match` |
| POST | `/api/v1/media/presign` | 预签名上传，返回 `fileKey` 与上传地址 |
| POST | `/api/v1/devices/push-token` | 注册/更新推送 token |
| DELETE | `/api/v1/devices/push-token` | 退出登录/解绑失效 token |
| GET | `/api/v1/conversations/{convId}/members?cursor=&limit=` | 群成员分页 |

### 10.4 WebSocket 协议与序列号机制

统一帧结构：

```json
{ "ver": 1, "type": "MSG_SEND", "reqId": "req_001", "ts": 1733102580000, "data": {} }
```

关键帧：`AUTH`、`AUTH_OK`、`PING/PONG`、`MSG_SEND`、`MSG_ACK`、`MSG_PUSH`、`READ_SYNC`、`MSG_RECALL`、`MSG_EDIT`、`PRESENCE_SYNC`、`SUB_CONV/UNSUB_CONV`、`KICK`、`ERROR`。字段见附录 A。

**seq 分配与空洞处理**：

- 采用会话维度号段分配 + DB 事务落库：按 `convId` 从 Redis `INCRBY` 预取号段或会话序号表原子递增分配 `seq`，随消息写入 `messages` 并确认；发送失败/回滚导致未落库的 `seq` 视为**允许空洞**。
- 客户端维护 `contiguousSeq`（已连续确认最大序号）与 `maxSeenSeq`（已见最大序号）。
- 收到 `push.seq > contiguousSeq + 1` 时，仅在缺口跨度 `<= 50` 且距上次同类补拉超过冷却（如 1s）时发起区间补拉；补拉确认中间空洞或达到上界后推进 `contiguousSeq`，**不因历史空洞死循环补拉**。
- 补拉结果按 `msgId` 去重、按 `seq` 升序并入；仍存在未覆盖缺口标记 `gapDetected`，后续重连/进入会话重试。

**幂等**：

- 分片内：`messages` 建立 `uk_conv_sender_client_msg (conv_id, sender_id, client_msg_id)`；同会话重发命中冲突返回已有 `msgId/seq`。
- 跨分片/网关级：Redis 幂等键 `idem:msg:{senderId}:{clientMsgId}`（TTL 24h，记录 `msgId/seq/status`）快速短路，DB 唯一索引兜底。
- 可靠投递：消息与 `message_outbox` 发件箱记录在同一事务写入。事务提交后立即尝试发布并标记成功；Redis 发布失败时保留未发布记录，由调度任务重试。投递语义为至少一次，客户端按 `msgId`/`clientMsgId` 幂等合并，并以 `seq` 增量补拉兜底。

**已读回执**：按会话维度游标 `lastReadSeq` 上报；服务端持久化后向该用户其他在线设备推送 `READ_SYNC`，向发送方推送已读状态更新。

**限流**：单连接滑动窗口/令牌桶；发送消息 `<= 20 条/秒`，心跳/控制帧 `<= 60 次/分钟`；超限返回 40029/50029 并视严重程度断开。

### 10.5 数据表与分表

- `users`：用户基础信息、头像、状态、隐私设置。
- `conversations`：`id`、`type`、`last_seq`、`last_msg_id`、`last_msg_preview`、`last_msg_time`。
- `conversation_members`：`conv_id`、`user_id`、`role`、`muted_until`、`pinned`、`last_read_seq`、`draft`、`draft_updated_at`。
- `messages`：`msg_id` 雪花主键、`conv_id`、`seq`、`sender_id`、`client_msg_id`、`content_type`、`content`、`reply_to_msg_id`、`status`、`version`、`created_at`、`updated_at`。
- `message_outbox`：`msg_id`、`conv_id`、`payload`、`attempts`、`published_at`、`created_at`；与消息同事务写入，记录 Redis 事件是否已发布；仅保存投递控制信息，不替代消息本身。
- `message_read_cursors`（可选）：群已读统计。
- `message_edit_histories`（可选）：编辑快照，默认向发送者/合规审计开放。
- `message_reactions`：消息回应，按会话/消息/用户/回应码去重。
- `user_devices` / `device_push_tokens`：设备会话、令牌吊销与推送令牌登记。
- `media_objects`：上传对象元信息和异步扫描状态。
- `friendships` / `audit_events`：好友关系与审计记录。好友关系状态流转已定稿：
  - `PENDING`：一方发起申请，`requested_by` 为发起方；双方先后互发申请时直接转为 `ACCEPTED`。
  - `PENDING → ACCEPTED`：对方同意。
  - `PENDING → REJECTED`：对方拒绝；被拒绝后任一方可重新发起，记录回到 `PENDING`。
  - `ACCEPTED → DELETED`：任一方删除好友。
  - `blocked_by_user_id` 非空表示已拉黑，可覆盖上述任一状态；拉黑期间对方不能发起申请，且双方不再出现在彼此通讯录中。
  - 状态取值以 `com.zerok.echo.common.core.enums.FriendshipStatus` 为准，代码中禁止散落状态字符串。
- schema 初始化由 `database/init/001_schema.sql` 一次性建立全部表结构；该文件是结构的唯一真源，不再使用版本迁移脚本，改动规则见 `database/README.md`。
- 分表：单表超千万行后按 `conv_id` 哈希分库分表（如 16 库 × 64 表）或按月分区 + 冷热归档；建立 `uk_conv_seq (conv_id, seq)` 与 `uk_conv_sender_client_msg`。
- 初始 schema：`database/init/001_schema.sql` 创建 `echo_chat` 数据库及全部业务表；当前尚未接入 Flyway/ORM，表结构直接演进在该文件上。

### 10.6 群聊权限模型

角色：`OWNER > ADMIN > MEMBER`。

- `MEMBER`：发送允许类型消息；撤回本人时限内（默认 2 分钟）消息；查看群成员与共享文件；修改群昵称。
- `ADMIN`：禁言/解除禁言普通成员、踢出普通成员、撤回违规消息（不受本人 2 分钟限制但需审计）、置顶公告/消息、邀请成员（视群设置）；不含解散群、转让群主。
- `OWNER`：全部权限，任免管理员、转让群主、解散群聊、全员禁言、入群审批。
- 编辑：仅发送者本人，仅限 `TEXT` 及指定可编辑类型，默认 5 分钟内、最多 5 次；`PATCH` 携带 `expectedVersion`/`If-Match`，版本冲突返回 30002/30004。
- 引用联动：撤回后原位置替换为系统提示；被引用消息撤回时引用块显示“原消息已撤回”；编辑后引用块同步显示编辑后内容，正文旁展示“已编辑”。

### 10.7 内容审核与文件扫描

- 同步敏感词：`MSG_SEND` 落库前轻量同步拦截，命中不生成正式消息，返回 `40003`。
- 异步深度审核：先落库并返回 `MSG_ACK` 保证体验；异步命中违规后服务端执行 `MSG_RECALL reason=audit` 并通知发送方。
- 文件：客户端 `/media/presign` 获取地址与 `fileKey` → 直传 OSS/MinIO → 确认/发送消息携带 `fileKey` 与元信息 → 服务端异步扫描：`SCAN_PENDING → SCAN_PASSED / SCAN_REJECTED`；未完成前发送者端显示“安全检测中”或允许预览自有文件；不通过则屏蔽下载/展示并通知。
- `content` JSON schema 见附录 C。

### 10.8 推送与在线状态

- 在线状态：`ONLINE / AWAY / OFFLINE`；心跳超时 30s 判定离线并清理路由。
- 多端路由：某端活跃且未停留在对应会话时触发应用内提示；所有设备离线或 App 后台时通过 APNs/FCM/厂商通道推送。
- 设备 token：`POST /api/v1/devices/push-token` 绑定 `userId/deviceId/platform/pushToken/appVersion`；`DELETE` 解绑；`InvalidToken` 自动失效。
- 通知：Payload 携带 `convId` 与 `seq/msgId`；点击深链 `/m/chat/:convId?seq=` 或 `/chat/:convId?seq=`；App 角标与服务端全局未读数对齐；同会话短时连续消息按会话聚合；免打扰支持会话级与全局时段（按用户时区）；锁屏默认仅展示发送者与“发来一条新消息”，用户可开启详情预览。

### 10.9 群系统消息、搜索与数据生命周期

- 系统消息：入群、退群、禁言、解除禁言、公告变更、群主转让、撤回均生成 `SYSTEM` 消息并分配 `seq`，保证时间线一致；成员列表分页；中小群写扩散/会话序列号推送，超大规模群结合读扩散/按需拉取与在线成员路由控制扇出。
- 搜索：会话列表本地瞬时过滤（名称、备注、草稿）；聊天记录优先本地已缓存消息（关键词、发送者、类型），不足调服务端分页搜索返回 `msgId/seq`，点击 `aroundSeq` 定位；索引 `(conv_id, seq)`、`(conv_id, created_at)`，中文按规模采用前缀/分词/全文索引。
- 生命周期：热表保留近期数据，历史归档冷表/分区并支持游标跨区间查询；账号注销按合规清理或匿名化；审计日志独立留存；定期备份恢复演练。

---

## 11. 安全与合规

- Token：`accessToken` 不存放易受 XSS 窃取的明文全局/不安全存储；`refreshToken` 使用 `HttpOnly; Secure; SameSite` Cookie 或 App 安全存储；支持设备维度吊销。
- WS 鉴权：首帧 `AUTH` 校验生效；连接日志与网关日志脱敏 `token`、手机号与消息正文。
- CSRF：Bearer 接口不强制；Cookie refresh/写接口启用 CSRF Token / Origin 校验。
- 输入与渲染：富文本/消息渲染严格转义/过滤 HTML 与 `javascript:` 协议防 XSS。
- 文件：校验扩展名、真实 MIME/魔数、大小限制；对象存储防盗链；病毒/敏感内容扫描；预签名直传完成回调。
- 日志：手机号、邮箱、Token、消息明文按需脱敏。
- 合规：隐私政策、用户协议、推送权限说明、账号注销与数据删除流程。
- 限流防刷：连接数、消息发送速率、订阅会话数、上传频率按用户/设备/IP 维度限制；超限标准错误码。

---

## 12. 测试、监控、CI/CD 与版本兼容

- 单元测试：消息状态机、`seq` 排序、去重合并、已读游标、本地缓存迁移、权限校验、草稿冲突。
- E2E：桌面三栏交互、移动栈式路由、发消息、撤回、编辑、重连补拉、多端已读同步、通知深链、浮层返回优先级。
- 压测：WebSocket 长连接并发、消息吞吐、P95/P99 ACK 延迟、网关连接数、消息积压、Redis/MySQL 热点、重连风暴恢复时间。
- 监控：前端未捕获异常、Promise 拒绝、WebView 崩溃、白屏率、发送成功率、ACK 延迟、首屏/消息渲染耗时；后端连接数、积压队列长度、5xx/错误码率告警。
- CI/CD：Lint + 类型检查 + 单测 → Web 构建发布 → `cap sync` → Android/iOS 打包签名与灰度。
- 版本兼容：协议新增字段可选；未知消息类型优雅降级“当前版本暂不支持该消息类型，请升级”；请求携带 `X-Client-Platform`、`X-Client-Version`；关键协议不兼容时强制更新弹窗。

---

## 13. 验收标准

| 编号 | 验收项 | 标准 |
|---|---|---|
| A1 | 双壳切换 | 同一实例跨断点切换后当前会话与草稿不丢失；URL 按规则 `replace` 重写 |
| A2 | 桌面骨架 | 三栏布局、详情抽屉折叠/拖拽/持久化、输入框快捷键、右键菜单正常 |
| A3 | 移动骨架 | 固定 3 Tab、聊天页推入/返回、系统侧滑返回、浮层返回优先级正常 |
| A4 | 跨端同步 | 多实例间会话列表、最后消息、未读数、已读游标、撤回/编辑、在线状态联动；不强制切换另一端会话 |
| A5 | 消息可靠性 | 发送中、ACK 替换、失败重试、幂等、按 `seq` 排序、按 `msgId` 去重闭环可用 |
| A6 | 键盘适配 | 软键盘弹起不遮挡输入栏，消息列表自动触底；“+”面板与键盘互斥 |
| A7 | 性能 | 中低端设备单会话 1000+ 条混合消息连续滚动流畅；低端机降级生效；目标 60fps |
| A8 | 调试模式 | 仅 `?debugDual=1` 或开发构建可双端并排；生产单壳 |
| A9 | 离线补拉与空洞恢复 | 断线期间多消息/空洞场景重连后连续无丢失、无死循环补拉 |
| A10 | 多端已读与未读 | 一端已读/发送后另一端未读数与免打扰全局红点正确更新且不回退 |
| A11 | 撤回与编辑 | 权限、时限、版本校验正确；实时同步且引用块状态同步更新 |
| A12 | 草稿冲突 | 多端编辑同一会话草稿时本地活跃输入不被静默覆盖且有明确提示 |
| A13 | 推送与审核 | 离线推送可达、点击深链精准定位；违规内容拦截或异步撤回；非法文件被拒绝 |
| A14 | 缓存迁移与多账号隔离 | Schema 升级/异常降级正常；切换账号无数据串号；发送队列重启恢复 |
| A15 | 安全基线 | Token 存储、WS 首帧鉴权、限流、日志脱敏、XSS/CSRF 防护通过检查 |

---

## 14. 实施路线

1. **协议与状态底座**：定稿 WS 信封协议、`clientMsgId/msgId/seq` 规则、发送/补拉状态机、已读游标与草稿冲突策略。
2. **后端与数据模型**：后端工程骨架、鉴权与错误码、REST 接口、消息/会话/成员表与分表、群聊 RBAC。
3. **本地缓存与多端同步**：ChatStorage 统一接口、schema 迁移、缓存清理、离线补拉、多实例未读/已读/撤回编辑同步。
4. **体验与工程化**：真机键盘与手势防冲突、虚拟滚动锚点、桌面快捷键与抽屉持久化、测试监控、CI/CD、安全合规。

---

## 15. 已知边界与后续专项

以下项不阻塞骨架开发，但进入对应专项前必须定稿：

- 消息类型与 `content` schema 最终字段、引用消息被撤回/编辑后的展示细节。
- 群聊系统消息、成员分页、大群写扩散/读扩散策略。
- 搜索中文分词、全文索引、跨分片搜索、权限过滤。
- 数据生命周期：保留期限、冷热归档跨表查询、账号注销删除、审计日志保留、备份恢复。
- 部署与容量：多节点 WS + Redis 路由 + MySQL 分片 + OSS 部署图、容量规划、压测 SLO、告警阈值。
- 可访问性与国际化细节：ARIA 播报频率、焦点管理、RTL、时间格式、多语言文案抽离。
- 是否引入独立平板壳；若引入需同步目录、路由、验收。

---

## 附录 A：WebSocket 帧字段表（草案）

| 帧类型 | data 关键字段 | 说明 |
|---|---|---|
| `AUTH` | `token`、`deviceId`、`platform`、`clientVersion`、`protocolVersion` | 首帧鉴权 |
| `AUTH_OK` | `protocolVersion`、`serverTime`、`onlineDevices` | 鉴权成功与版本协商 |
| `PING/PONG` | `timestamp` | 心跳保活 |
| `MSG_SEND` | `clientMsgId`、`convId`、`contentType`、`content`、`replyToMsgId` | 发送消息 |
| `MSG_ACK` | `clientMsgId`、`msgId`、`seq`、`serverTime` | 确认落库；失败带错误码 |
| `MSG_PUSH` | `msgId`、`convId`、`seq`、`senderId`、`contentType`、`content`、`replyToMsgId`、`serverTime` | 推送新消息 |
| `READ_SYNC` | `convId`、`userId`、`lastReadSeq`、`sourceDeviceId` | 已读游标上报与跨端同步 |
| `MSG_RECALL` | `convId`、`msgId`、`seq`、`operatorId`、`reason`、`serverTime` | 撤回广播 |
| `MSG_EDIT` | `convId`、`msgId`、`seq`、`version`、`content`、`updatedAt` | 编辑广播 |
| `PRESENCE_SYNC` | `userId`、`status`、`activeDevices`、`lastActiveAt` | 在线状态同步 |
| `SUB_CONV/UNSUB_CONV` | `convIds` | 订阅/取消订阅会话事件 |
| `KICK` | `reason`、`message` | 多设备踢下线；停止自动重连并引导重新登录 |
| `ERROR` | `reqId`、`code`、`message`、`retryable` | 统一错误帧 |

---

## 附录 B：补拉接口与合并规则

`GET /api/v1/conversations/{convId}/messages` 支持三种模式：

| 模式 | 参数 | 返回 |
|---|---|---|
| 向上翻历史 | `beforeSeq`、`limit` | `seq < beforeSeq` 的最新 `limit` 条，按 `seq` 升序，`hasMoreBefore` |
| 断线/缺口增量 | `afterSeq`，可选 `beforeSeq`、`limit`（默认 50，最大 200） | `seq > afterSeq` 消息，`hasMoreAfter`；为 true 时循环拉取至追平 |
| 深链定位 | `aroundSeq`、`limit` | 以 `aroundSeq` 为中心前后约 `limit/2` 条，返回 `targetSeq`、`hasMoreBefore/After` |

返回建议：

```json
{
  "messages": [],
  "hasMoreBefore": true,
  "hasMoreAfter": false,
  "nextCursor": { "beforeSeq": 1000, "afterSeq": 1030 },
  "gapDetected": false
}
```

合并规则：按 `msgId` 去重、按 `seq` 升序并入本地缓存；本地乐观消息按 `clientMsgId` 映射替换；拉取结果与本地仍存在未覆盖缺口时标记待补齐，禁止静默吞掉或无限补拉。

---

## 附录 C：消息 content schema（草案）

| contentType | content 结构 |
|---|---|
| `TEXT` | `{ "text": "...", "mentions": ["userId1"] }` |
| `IMAGE` | `{ "fileKey": "...", "url": "...", "width": 1080, "height": 1920, "size": 204800, "mime": "image/jpeg" }` |
| `VOICE` | `{ "fileKey": "...", "url": "...", "durationMs": 6200, "waveform": [0.2, 0.8] }` |
| `FILE` | `{ "fileKey": "...", "url": "...", "name": "报告.pdf", "size": 1048576, "mime": "application/pdf" }` |
| `QUOTE` | `{ "replyToMsgId": "...", "summary": "...", "content": { ... } }` |
| `LOCATION` | `{ "lat": 22.81, "lng": 108.36, "title": "...", "address": "..." }` |
| `SYSTEM` | `{ "subType": "MEMBER_JOIN|MEMBER_LEAVE|MUTE|ANNOUNCEMENT|RECALL", "actorId": "...", "targetIds": [], "text": "..." }` |

引用消息被撤回/编辑时，引用块显示“消息已撤回/已编辑”，点击按 `msgId` 定位；定位失败提示“消息不可用”。

---

## 附录 D：路由/断点矩阵

| 视口/设备 | 壳层 | 路由 |
|---|---|---|
| `< 768px` 或触控优先 | MobileShell | `/m/tabs/*`、`/m/chat/:convId` |
| `768px ~ 1023px` | 按触控工作台策略：视口宽度 `< 900px` 且竖屏走 MobileShell；宽屏 `>= 900px` 走 DesktopShell | 按壳层对应路由，跨断点 `replace` 重写 |
| `>= 1024px` | DesktopShell | `/chat`、`/chat/:convId`、`/contacts`、`/settings` |
| 平板横屏 | 无独立平板壳；具备宽屏工作台空间走 DesktopShell，否则 MobileShell | 同上 |
| 桌面小窗口缩窄 | 跨断点切 MobileShell | `replace('/m/chat/:convId')` 或 `replace('/m/tabs/sessions')`，不推历史 |
| 深链 `?seq=`/`?msgId=` | 任一端 | 无本地缓存时 `aroundSeq` 定位；失败提示 |

一级 Tab 使用 keep-alive；聊天页独立栈式路由；返回 pop 回原 Tab 栈位置；浮层优先响应返回关闭。

---

## 附录 E：本地缓存接口（草案）

```ts
interface ChatStorage {
  open(accountId: string): Promise<void>;
  close(): Promise<void>;
  migrate(): Promise<void>;
  clearAll(accountId: string): Promise<void>;
  upsertMessages(convId: string, messages: Message[]): Promise<void>;
  queryMessagesByRange(convId: string, opts: { beforeSeq?: number; afterSeq?: number; limit: number }): Promise<Message[]>;
  upsertConversations(conversations: Conversation[]): Promise<void>;
  getOutboxQueue(): Promise<OutboxItem[]>;
  upsertOutboxItem(item: OutboxItem): Promise<void>;
  removeOutboxItem(clientMsgId: string): Promise<void>;
  getDraft(convId: string): Promise<Draft | null>;
  putDraft(convId: string, draft: Draft): Promise<void>;
}
```

- 维护 `schema_version`，启动按版本迁移；迁移包裹事务；损坏或跨大版本失败时仅保留 auth 与基础会话骨架，清空受损消息表并触发服务端增量同步，不阻断进入应用。
- 端侧加密密钥由安全存储/WebCrypto 派生管理，不硬编码源码。
- 应用重启扫描 outbox，将重启前 `SENDING` 置为 `FAILED` 或按策略恢复发送队列，防止卡死。
- 缓存上限：单会话保留最近 N 条（默认 2000）或最近 30 天；超阈值按最久未访问会话淘汰。
- 退出登录/切换账号按 `userId` 命名空间隔离并清理旧账号缓存，防止串号。
