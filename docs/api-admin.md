# 管理后台接口

所有接口均要求 JWT 中的当前数据库角色为 `ADMIN`。后端同时使用 `/admin/**` URL 权限规则和 `@PreAuthorize("hasRole('ADMIN')")` 方法权限校验，普通用户访问返回 `403`。

## 管理员账号初始化

生产系统不内置公开的默认管理员密码。先通过注册接口创建专用账号，再由数据库管理员执行：

```sql
UPDATE `user`
SET `role` = 'ADMIN', `update_time` = CURRENT_TIMESTAMP
WHERE `username` = 'your_admin_username' AND `deleted` = 0;
```

更新后重新登录，使前端缓存的用户资料同步为 `ADMIN`，导航栏会显示“管理后台”。

开发环境可按顺序执行 `08-fix-encoding-and-seed-data.sql`、`09-admin-demo-data.sql` 创建本地演示管理员；生产 Compose 不挂载这两个脚本。

## 用户管理

### 用户列表

`GET /api/admin/users?page=1&size=20&keyword=&status=`

- `status`：`ENABLED`、`DISABLED`
- `keyword`：匹配用户名、昵称、邮箱或学校

### 启用或禁用用户

`PUT /api/admin/users/{id}/status`

```json
{ "enabled": false }
```

不能修改当前管理员自己的状态，也不能通过该接口禁用其他管理员。账号禁用后，密码登录、已有 JWT 和 WebSocket 连接的再次认证都会失效。

## 商品管理

新发布或修改后的商品状态为 `PENDING`，仅审核通过后的 `ON_SALE` 商品会出现在公开商品列表中。

### 商品列表

`GET /api/admin/goods?page=1&size=20&keyword=&status=PENDING`

状态支持：`PENDING`、`ON_SALE`、`REJECTED`、`RESERVED`、`SOLD`、`OFF_SHELF`。

### 审核商品

`PUT /api/admin/goods/{id}/audit`

```json
{ "decision": "APPROVED" }
```

`decision` 支持 `APPROVED` 或 `REJECTED`。交易锁定及已售商品不能修改审核状态。

### 删除违规商品

`DELETE /api/admin/goods/{id}`

执行逻辑删除。存在进行中订单的商品不能删除。

## 举报管理

### 举报列表

`GET /api/admin/reports?page=1&size=20&keyword=&status=PENDING`

状态支持 `PENDING`、`RESOLVED`、`REJECTED`。

### 处理举报

`PUT /api/admin/reports/{id}/handle`

```json
{
  "status": "RESOLVED",
  "handleResult": "已核查并处理违规内容"
}
```

只有待处理举报能提交处理结果，接口使用条件更新避免管理员并发重复处理。

## 订单管理

`GET /api/admin/orders?page=1&size=20&keyword=&status=`

关键词匹配订单编号或商品名称；状态支持 `WAIT_CONFIRM`、`TRADING`、`FINISHED`、`CANCEL`。

## 分类管理

- `GET /api/admin/categories`
- `POST /api/admin/categories`
- `PUT /api/admin/categories/{id}`
- `DELETE /api/admin/categories/{id}`

创建与修改请求包含 `name`、`sortOrder`、`enabled`。仍有关联商品的分类不能直接删除，应先停用。

## 数据统计

`GET /api/admin/statistics`

返回用户总数、未删除商品总数、订单总数和待处理举报数量。

## 评论管理

- `GET /api/admin/reviews?page=1&size=20&keyword=`：分页查询真实评价数据。
- `DELETE /api/admin/reviews/{id}`：删除违规评价。

## 系统设置

`GET /api/admin/settings`

返回平台展示名称、注册与商品审核开关、上传大小、CORS 白名单以及 Redis 限流启用状态。该接口只展示后端当前生效配置，不在前端伪造或持久化配置。
