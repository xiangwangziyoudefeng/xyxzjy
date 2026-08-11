# Campus Market 毕业设计系统说明

本文面向毕业设计说明书撰写，集中说明 Campus Market 的系统架构、数据库设计、功能模块和核心技术。接口明细、部署操作及生产检查分别见 `docs/api.md`、`docs/deployment.md` 和 `docs/production-readiness.md`。

## 1. 系统架构图说明

### 1.1 总体架构

```mermaid
flowchart TB
    U[学生用户] --> FE[Vue 3 用户端<br/>localhost:5173]
    A[平台管理员] --> AF[Vue 3 管理端<br/>localhost:5174]
    FE -->|HTTPS / REST| NG[Nginx 统一网关]
    AF -->|HTTPS / REST| NG
    FE -->|WebSocket / STOMP| NG
    NG -->|/api| BE[Spring Boot 3 API 服务<br/>localhost:8080]
    NG -->|/ws| BE
    BE --> SEC[Spring Security<br/>JWT + RBAC]
    BE --> MYSQL[(MySQL 8<br/>业务持久化)]
    BE --> REDIS[(Redis 7<br/>缓存、令牌、限流)]
    BE --> MINIO[(MinIO<br/>商品图片)]
```

系统采用前后端分离的 B/S 架构。用户端与管理端均为 Vue 单页应用，但入口、路由和权限彼此独立；Spring Boot 只承担 API、鉴权和业务逻辑，不承载管理网页。Nginx 在生产环境中统一提供静态资源、反向代理、WebSocket 升级、安全响应头和边缘限流。

### 1.2 后端分层

```mermaid
flowchart LR
    C[Controller<br/>协议与参数校验] --> S[Service<br/>事务与业务规则]
    S --> M[Mapper<br/>MyBatis Plus]
    M --> DB[(MySQL)]
    S --> R[(Redis)]
    S --> O[MinIO / 本地文件]
    F[Security Filter] --> C
    E[GlobalExceptionHandler] --> C
```

- Controller：接收 HTTP 请求、执行 Jakarta Validation、调用业务服务，并返回统一 `Result<T>`/`ApiResponse<T>`。
- Service：实现商品状态、订单状态机、所有权校验、缓存一致性和事务边界。
- Mapper：通过 MyBatis Plus 完成分页、条件查询、逻辑删除和安全更新，复杂统计在数据库侧聚合。
- Security：JWT 过滤器恢复用户身份，数据库 RBAC 加载角色与权限，URL 规则和方法授权共同保护管理接口。
- Infrastructure：Redis 保存 Refresh Token、商品缓存和限流计数；MinIO 保存图片对象；WebSocket/STOMP 推送实时聊天消息。

### 1.3 关键访问链路

1. 浏览器访问 Vue 路由，Vite 开发代理或 Nginx 将 `/api` 转发到 Spring Boot。
2. 登录成功后客户端保存短期 Access Token 和可轮换 Refresh Token，请求拦截器自动添加 `Authorization: Bearer <token>`。
3. Access Token 失效时客户端只发起一次刷新请求；刷新失败则清理本地会话、跳转登录页并保留原访问地址。
4. 后端完成身份、权限和参数校验后进入事务服务，最终访问 MySQL、Redis 或 MinIO。
5. 所有成功和失败响应均携带业务码、消息、时间戳及请求标识，前端统一展示可理解的中文提示。

## 2. 数据库设计说明

### 2.1 设计原则

- 数据库、连接和所有业务表统一使用 `utf8mb4`，保证中文和扩展字符正确存储。
- 主业务关系通过外键约束；用户名、邮箱、订单编号及收藏关系使用唯一索引防止重复数据。
- 商品和用户支持逻辑删除，订单保留商品标题、封面和金额快照，避免源商品变化破坏历史订单。
- 高频查询按“用户/状态/时间”“分类/状态/时间”等组合建立索引。
- 金额使用 `DECIMAL(10,2)`，不使用浮点类型；状态通过枚举语义和数据库检查约束共同限定。

### 2.2 核心实体关系

```mermaid
erDiagram
    USER ||--o{ GOODS : publishes
    CATEGORY ||--o{ GOODS : classifies
    GOODS ||--o{ GOODS_IMAGE : contains
    USER ||--o{ ORDERS : buys
    USER ||--o{ ORDERS : sells
    GOODS ||--o{ ORDERS : snapshots
    USER ||--o{ MESSAGE : sends
    USER ||--o{ MESSAGE : receives
    USER ||--o{ FAVORITE : owns
    GOODS ||--o{ FAVORITE : collected
    ORDERS ||--o| REVIEW : produces
    GOODS ||--o{ REVIEW : receives
    USER ||--o{ REPORT : submits
    GOODS ||--o{ REPORT : targets
    USER ||--o{ USER_ROLE : assigned
    ROLE ||--o{ USER_ROLE : contains
    ROLE ||--o{ ROLE_PERMISSION : grants
    PERMISSION ||--o{ ROLE_PERMISSION : mapped
```

### 2.3 数据表说明

| 表 | 作用 | 关键字段与约束 |
|---|---|---|
| `user` | 用户身份与资料 | `username`、`email` 唯一；密码保存 BCrypt 哈希；`status` 控制启停 |
| `category` | 商品分类 | 分类名唯一，支持排序和停用 |
| `goods` | 商品主体 | 关联卖家和分类；价格检查；状态为待审核、在售、预订、售出等 |
| `goods_image` | 商品多图 | 关联商品，`goods_id + sort_order` 唯一，保存 MinIO 或本地相对 URL |
| `orders` | 交易订单 | 订单号唯一；保存买卖双方和商品快照；金额大于零 |
| `message` | 私聊消息 | 保存发送方、接收方、正文和时间，禁止给自己发送 |
| `favorite` | 商品收藏 | `user_id + goods_id` 唯一，避免重复收藏 |
| `review` | 完成订单评价 | 一个订单最多一条评价，评分限制为 1 至 5 分 |
| `report` | 举报与处理结果 | 至少指定用户或商品之一，记录处理人和处理时间 |
| `role` / `permission` | RBAC 定义 | 角色码、权限码唯一 |
| `user_role` / `role_permission` | RBAC 多对多关系 | 组合唯一键避免重复授权 |

### 2.4 状态机设计

商品主流程为 `PENDING → ON_SALE → RESERVED → SOLD`，审核拒绝进入 `REJECTED`，卖家可将未交易商品置为 `OFF_SHELF`。订单主流程为 `WAIT_CONFIRM → TRADING → FINISHED`，符合规则的未完成订单可以进入 `CANCEL`。创建订单时使用条件更新原子预订商品，避免多个买家同时购买同一商品；取消或完成订单时同步恢复或完成商品状态。

### 2.5 初始化与迁移

`database/init` 下 SQL 按编号执行。01—07、10—11 属于结构或生产迁移；08、09 仅用于开发环境中文数据和演示账号。生产环境明确排除开发种子脚本，已有数据卷升级前应先备份，再按顺序执行尚未应用的迁移。

## 3. 功能模块说明

### 3.1 学生用户端

| 模块 | 主要功能 |
|---|---|
| 首页 | Banner、分类入口、热门商品、猜你喜欢、最新商品 |
| 账号 | 注册、登录、刷新令牌、个人资料、登录失效回跳 |
| 商品 | 搜索筛选、分页排序、详情轮播、发布编辑、图片上传、我的商品 |
| 交易 | 创建订单、买家订单、卖家订单、确认、取消、完成 |
| 社交 | 收藏、完成订单评价、卖家信息、实时聊天和历史消息 |
| 体验 | 响应式布局、懒加载、默认图片、错误重试、空状态和 404 页面 |

### 3.2 管理端

| 模块 | 主要功能 |
|---|---|
| Dashboard | 用户、商品、订单、已完成交易额、完成率、客单价及最近订单 |
| 用户管理 | 搜索、分页、角色状态、启用与禁用 |
| 商品管理 | 搜索筛选、详情、审核通过/拒绝、违规商品删除 |
| 订单管理 | 订单编号、买卖双方、金额、状态和创建时间查询 |
| 分类管理 | 新增、修改、排序、启停与使用约束 |
| 内容治理 | 评论管理、举报处理和处理结果留痕 |
| 分析设置 | 交易效率分析、运行配置展示、管理员个人资料 |

### 3.3 后端支撑模块

后端统一提供认证、用户、商品、文件、订单、收藏、评价、消息、举报和管理员 API。公共商品及分类允许匿名访问；个人业务要求登录；`/api/admin/**` 只允许具备 ADMIN 角色和对应权限的账号访问。普通用户即使绕过前端路由，也会在后端收到 403 响应。

## 4. 核心技术说明

### 4.1 JWT 与 Refresh Token 轮换

Access Token 有效期短且只通过请求头传输；Refresh Token 保存在 Redis，并在刷新成功后立即轮换。旧 Refresh Token 失效，降低复制令牌被重复利用的风险。账号禁用后，数据库身份加载会阻止后续授权。

### 4.2 数据库 RBAC

系统通过 `role`、`permission`、`user_role`、`role_permission` 四表表达多对多权限关系。登录身份从数据库加载角色和权限，Spring Security 同时执行 URL 访问控制与方法级权限判断。前端路由守卫只改善交互，不能替代后端鉴权。

### 4.3 Redis 缓存与一致性

商品列表和详情采用 Cache-Aside。列表缓存键包含查询参数摘要与全局版本，详情以商品 ID 建键；缓存不可用时自动回源 MySQL。发布、编辑、审核、删除及订单状态改变后，在事务提交阶段递增列表版本并清除详情缓存，避免回滚事务污染缓存。

### 4.4 Redis 接口限流

认证、普通读取和写入请求按不同策略在 Redis 中计数，超过阈值返回 429。生产 Nginx 还提供边缘限流和连接限制，构成网关与应用双层防护；Redis 异常时由应用配置决定降级策略并记录日志。

### 4.5 图片存储与前端容错

上传接口校验文件类型、扩展名和大小，再写入 MinIO 或配置的本地目录，数据库只保存相对 URL。商品图片使用懒加载；字段为空、URL 无效或网络加载失败时统一切换到本地默认商品图，避免裂图和页面抖动。

### 4.6 WebSocket 实时聊天

聊天基于 WebSocket/STOMP。握手和订阅阶段校验 JWT，服务端保存消息后再向目标用户队列推送；离线用户重新进入会话时可通过 REST 分页读取历史记录，从而兼顾实时性与可靠性。

### 4.7 统一响应与异常处理

后端通过统一响应对象输出 `code`、`message`、`data`、`timestamp` 和 `requestId`。`GlobalExceptionHandler` 分别处理参数、业务、权限、数据库和未知异常，数据库堆栈不会返回浏览器；请求日志通过 `requestId` 串联，日志文件按日期和大小滚动。

### 4.8 前端工程化

两端均使用 Vue 3、TypeScript、Vite、Vue Router、Pinia、Axios 和 Element Plus。请求拦截器负责令牌注入及并发刷新，响应层统一处理业务错误和会话失效；Rollup `manualChunks` 拆分 Vue、Element Plus、ECharts 等依赖，降低首屏主包体积。用户端以设计令牌统一颜色、圆角、阴影、间距和响应式断点，管理端采用独立企业后台布局。

## 5. 测试与验收说明

- 后端执行 `mvn clean package`，覆盖认证、权限、商品、订单、聊天与管理接口集成测试。
- 用户端和管理端分别执行 `npm run build`，由 TypeScript 和 Vite 校验类型、路由与生产构建。
- 源码、配置、SQL 和文档执行乱码特征扫描；数据库与 HTTP 统一采用 UTF-8/utf8mb4。
- 关键验收包括普通用户访问管理接口返回 403、过期登录可恢复原页面、图片失败显示默认图、未知路由显示 404、Dashboard 数据来自真实数据库聚合。
