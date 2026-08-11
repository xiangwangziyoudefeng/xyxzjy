# Campus Market 系统架构

## 分层

- `controller`：HTTP/STOMP 协议适配、请求校验和统一响应。
- `service` / `service.impl`：业务规则、权限边界、事务和缓存一致性。
- `mapper`：MyBatis Plus 数据访问及订单状态原子更新。
- `entity`：数据库持久化对象。
- `dto` / `vo`：输入与输出隔离，禁止直接暴露 Entity。
- `security`：JWT、当前用户、REST 401/403、WebSocket CONNECT 认证。
- `config`：安全、WebSocket、分页、审计字段、请求日志。
- `exception`：业务、校验、数据库和未知异常统一映射。

## 请求链路

```text
Nginx
  → X-Forwarded-* / rate limit / body limit
  → RequestLoggingFilter (requestId)
  → Spring Security + JwtAuthenticationFilter
  → Controller + Jakarta Validation
  → @Transactional Service
  → MyBatis Plus Mapper
  → MySQL / Redis
  → ApiResponse
```

## 关键一致性设计

### 下单

`UPDATE goods ... WHERE status = 'ON_SALE'` 原子预订商品。只有一个并发请求能更新成功，订单插入与商品状态变更处于同一事务。取消订单恢复 `ON_SALE`，完成订单转为 `SOLD`。

### 商品审核

新发布和修改后的商品状态为 `PENDING`。管理员审核通过后成为 `ON_SALE`，拒绝后成为 `REJECTED`。公开列表和详情只读取 `ON_SALE`。

### 商品缓存

详情缓存键为 `campus-market:goods:detail:{id}`。公开列表使用 `campus-market:goods:list:{version}:{queryHash}`，商品状态或内容变化在事务提交后递增版本号，避免多实例下执行大范围 Redis SCAN。缓存写入失败自动回源；浏览量仍通过 MySQL 原子递增。

### 图片存储

开发机可使用本地目录；Docker full profile 和生产环境使用 MinIO。对象字节存入 MinIO，`goods_image` 只保存相对 URL，Nginx 通过 `/storage/` 反向代理公开商品图片。

### 消息

消息先写 MySQL，事务提交后再通过用户专属 STOMP 队列推送。接收者离线时不会丢失业务记录，可通过历史接口恢复。

## 单实例与水平扩容

REST 服务无 Session，可水平扩容。当前 WebSocket 在线用户和 Simple Broker 位于单进程内存，适合单实例生产或校园试运行；扩容到多实例时应使用 RabbitMQ STOMP Broker Relay、共享在线状态和负载均衡 WebSocket 支持。

## 数据与安全边界

- MySQL 是业务事实来源；Redis 仅承担可丢弃缓存。
- Nginx 是生产唯一公网入口。
- 数据库与 Redis 只在 Docker 内部网络开放。
- JWT 权限每次请求都会重新加载数据库用户，账号禁用和角色变化即时生效。
- 日志禁止记录密码、JWT、聊天正文和完整请求体。
