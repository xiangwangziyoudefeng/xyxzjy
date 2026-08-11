# Campus Market

## 项目介绍

Campus Market（校园闲置物品交易平台）是面向高校学生的前后端分离二手交易系统，提供账号、商品、交易、即时聊天和运营管理能力。项目采用 Java 17、Spring Boot 3、Vue 3、MySQL、Redis、MinIO、WebSocket、Docker 与 Nginx，包含完整的生产配置、统一日志、异常处理、接口校验、集成测试和部署文档。

平台围绕“发布闲置—发现商品—沟通卖家—创建订单—确认交易—完成评价”形成真实数据库驱动的交易闭环；用户端与管理端独立部署，后端统一提供 REST API 和 WebSocket 服务，适合作为 Java 全栈类毕业设计、课程设计及单实例校园应用的工程参考。

## 功能说明

- 用户：注册、登录、Access Token + Redis Refresh Token 轮换、个人资料、账号禁用即时生效
- 商品：分类、发布、审核、分页筛选、关键词搜索、我的商品、懒加载图片、MinIO 上传、详情、浏览量、修改和逻辑删除
- 交易：下单、卖家确认、买家完成、取消、商品原子预订、收藏和完成订单评价
- 聊天：JWT WebSocket/STOMP、在线连接管理、单聊推送和历史消息
- 管理：独立 Vue 管理端、Dashboard、用户/商品/订单/分类/评论/举报、数据分析和系统设置
- 权限：role、permission、user_role、role_permission 四表 RBAC，兼容历史角色字段
- 运维：Redis 商品列表/详情缓存与接口限流、Swagger OpenAPI、按日滚动日志、Docker Compose、Nginx 限流与安全头

## 技术栈

| 层次 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 3、Spring MVC、Spring Security、JWT、MyBatis Plus、WebSocket |
| 数据 | MySQL 8、Redis 7、MinIO、HikariCP |
| 前端 | Vue 3、TypeScript、Vite、Vue Router、Pinia、Element Plus、Axios、STOMP.js、ECharts |
| 部署 | Linux、Docker、Docker Compose、Nginx |
| 质量 | Jakarta Validation、统一异常、结构化日志、Actuator、JUnit/MockMvc/WebSocket 集成测试 |

## 系统架构

```text
Browser
  │ HTTPS / WebSocket
  ▼
Nginx ── Vue SPA / static cache / rate limit / security headers
  │ /api
  ▼
Spring Boot
  ├── Spring Security + Access/Refresh JWT + Database RBAC
  ├── Controller → Service → Mapper
  ├── WebSocket/STOMP
  ├── Redis goods detail cache
  └── Actuator health
       │                 │
       ▼                 ▼
    MySQL 8           Redis 7
```

商品列表与详情缓存均采用 Cache-Aside。公开列表键包含查询参数哈希和全局版本号，默认 2 分钟；详情默认 10 分钟。Redis 故障自动回源 MySQL，商品修改、审核、删除以及订单状态变化在事务提交后递增列表版本并清除详情缓存。

## 项目结构

```text
campus-market/
├── backend/                    # Spring Boot 后端与集成测试
├── frontend/                   # Vue 3 前端
├── admin-frontend/             # Vue 3 + Element Plus + ECharts 管理端
├── database/init/              # 01-07、10-11 生产脚本；08-09 开发数据
├── docker/
│   ├── backend.Dockerfile
│   ├── frontend.Dockerfile
│   ├── docker-compose.dev.yml
│   ├── docker-compose.prod.yml
│   └── nginx/                  # Nginx 主配置与站点配置
├── docs/                       # 架构、API、部署与生产检查文档
├── .env.example
├── .env.production.example
└── README.md
```

详细的分层职责、关键链路和部署边界见 [毕业设计系统说明](docs/graduation-design.md) 与 [系统架构文档](docs/architecture.md)。

## 部署说明

### 本地开发

要求：JDK 17、Maven 3.9+、Node.js 20.19+/22.12+、npm 10+、Docker Compose v2。

```bash
cp .env.example .env
# 修改 .env 中的所有密码和 JWT_SECRET
docker compose --env-file .env -f docker/docker-compose.dev.yml up -d

cd backend
mvn spring-boot:run

# 新终端
cd frontend
npm ci
npm run dev

# 新终端
cd admin-frontend
npm ci
npm run dev
```

如需由 Compose 同时启动 backend、frontend 与 nginx 网关：

```bash
docker compose --profile full --env-file .env -f docker/docker-compose.dev.yml up -d --build
```

- 前端：`http://localhost:5173`
- 管理端：`http://localhost:5174`
- 后端：`http://localhost:8080/api`
- 健康检查：`http://localhost:8080/api/actuator/health`
- Swagger UI：`http://localhost:8080/api/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/api/v3/api-docs`
- MinIO API / 控制台：`http://localhost:9000` / `http://localhost:9001`

## 构建与测试

```bash
cd backend
mvn -B clean test

cd ../frontend
npm ci
npm run build

cd ../admin-frontend
npm ci
npm run build
```

### 测试账号

开发环境执行 `08-fix-encoding-and-seed-data.sql` 与 `09-admin-demo-data.sql` 后，可使用：

- 普通用户：`campus_demo / Campus@123`
- 管理员：`campus_admin / Campus@123`

这两个账号只用于本地开发；生产 Compose 明确排除 08、09 开发脚本。

后端测试使用 H2 MySQL 兼容模式且关闭 Redis 缓存，不修改开发数据库；其中 WebSocket 测试会启动随机端口的真实服务，验证两个 JWT 用户互发与持久化。

## 生产部署

```bash
cp .env.production.example .env.production
# 填写强随机密钥、生产域名
docker compose --env-file .env.production -f docker/docker-compose.prod.yml config
docker compose --env-file .env.production -f docker/docker-compose.prod.yml up -d --build
```

生产 Compose 只暴露独立 Nginx 网关，MySQL、Redis、MinIO、前端静态服务和后端均位于内部网络。完整的 HTTPS、备份、升级、回滚、日志和管理员初始化步骤见 [生产部署教程](docs/deployment.md)。

## API 与文档

- [API 总览](docs/api.md)
- [用户 API](docs/api-user.md)
- [商品 API](docs/api-goods.md)
- [订单 API](docs/api-orders.md)
- [聊天 API](docs/api-chat.md)
- [管理后台 API](docs/api-admin.md)
- [系统架构](docs/architecture.md)
- [毕业设计系统说明](docs/graduation-design.md)
- [生产部署教程](docs/deployment.md)
- [生产就绪检查报告](docs/production-readiness.md)

## 安全约定

- 仓库不提供生产管理员和生产密钥；开发管理员仅由 09 脚本创建。
- 生产配置缺少 JWT、MySQL、Redis 密钥或允许来源时启动失败。
- 密码使用 BCrypt；短期 Access Token 仅通过 Authorization 头传输，Refresh Token 在 Redis 中单次轮换。
- RBAC 权限从数据库实时装载；ADMIN URL 规则与方法权限形成双层保护。
- 应用层 Redis 分组限流与 Nginx 边缘限流共同防护认证、读写接口。
- API 不返回密码、数据库异常、堆栈或内部实现细节。
- 所有输入在服务端校验；所有写操作执行所有权、角色及状态机检查。
- Nginx 对认证接口和通用 API 限流，并限制连接数和请求体。

## 数据库升级

开发环境全新 MySQL 数据卷会按顺序执行全部脚本；生产 Compose 挂载 01-07、10 收藏评价和 11 RBAC，明确排除 08-09 开发种子。已有数据卷不会自动执行新脚本；上线升级前必须备份数据库，并依次应用尚未执行的 10、11 脚本。禁止对生产数据卷使用 `docker compose down -v`。

## 企业运行规范

- 发布前依次完成后端测试打包、用户端构建、管理端构建和 Compose 配置校验。
- 密钥只通过环境变量或密钥管理服务注入，禁止写入镜像、源码和前端构建产物。
- 数据库迁移必须编号、评审、备份并在预发布环境演练；开发种子不得进入生产。
- 建议采集 Actuator 指标、结构化日志和 `X-Request-ID`，为 5xx、数据库连接、Redis、限流和登录失败建立告警。
- 图片上传目录与 MySQL、Redis 数据卷应纳入备份策略，并定期执行恢复演练。
- 多实例部署时应使用共享 Redis 和外部消息代理，并在负载均衡层正确转发 WebSocket。

## 生产边界

代码和容器配置已达到单实例生产部署基线。真实运营仍必须配置 HTTPS、密钥管理、自动备份、集中日志、监控告警、容量压测和恢复演练。多实例聊天需要外部 STOMP Broker；海量搜索需要专用搜索引擎。详见生产就绪检查报告。
