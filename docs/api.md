# Campus Market API 总览

## 通用约定

- 开发基础地址：`http://localhost:8080/api`
- 生产环境统一通过 Nginx 的同源 `/api` 访问
- Content-Type：`application/json; charset=UTF-8`
- 鉴权：`Authorization: Bearer <JWT>`
- 所有数据库 `BIGINT` ID 在 JSON 中以字符串返回，避免 JavaScript 精度丢失
- 时间采用 ISO-8601 格式
- 分页从 `page=1` 开始，`size` 最大为 100
- 每个响应包含 `X-Request-ID` 响应头及同名 `requestId` 字段，排障时应一并提供

统一成功响应：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": "2026-08-03T02:39:22Z",
  "requestId": "ac98c21b57ea4ab8a66a240d22926286"
}
```

统一错误响应：

```json
{
  "code": 400,
  "message": "请求参数校验失败",
  "timestamp": "2026-08-03T02:39:22Z",
  "requestId": "ac98c21b57ea4ab8a66a240d22926286"
}
```

## 接口清单

| 模块 | 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|---|
| 用户 | POST | `/auth/register` | 公开 | 用户注册（推荐入口） |
| 用户 | POST | `/auth/login` | 公开 | 登录并签发 JWT（推荐入口） |
| 用户 | POST | `/user/register` | 公开 | 兼容旧客户端的注册入口 |
| 用户 | POST | `/user/login` | 公开 | 兼容旧客户端的登录入口 |
| 用户 | GET | `/user/info` | USER/ADMIN | 当前用户资料 |
| 用户 | PUT | `/user/info` | USER/ADMIN | 修改当前用户资料 |
| 分类 | GET | `/categories` | 公开 | 启用分类列表 |
| 商品 | POST | `/goods` | USER/ADMIN | 发布待审核商品 |
| 商品 | GET | `/goods/list` | 公开 | 分页、分类和关键词检索 |
| 商品 | GET | `/goods/my` | USER/ADMIN | 当前用户发布的商品 |
| 商品 | GET | `/goods/{id}` | 公开 | 商品详情及浏览量递增 |
| 商品 | PUT | `/goods/{id}` | 商品所有者 | 修改并重新提交审核 |
| 商品 | DELETE | `/goods/{id}` | 商品所有者 | 逻辑删除商品 |
| 文件 | POST | `/upload/image` | USER/ADMIN | 上传商品图片，返回相对 URL |
| 文件 | POST | `/files/images` | USER/ADMIN | 兼容图片上传地址 |
| 订单 | POST | `/orders/create` | USER/ADMIN | 创建订单并原子锁定商品 |
| 订单 | GET | `/orders/my` | USER/ADMIN | 我的买家订单 |
| 订单 | GET | `/orders/seller` | USER/ADMIN | 我的卖家订单 |
| 订单 | GET | `/orders/{id}` | 订单参与者 | 订单详情 |
| 订单 | PUT | `/orders/{id}/confirm` | 卖家 | 确认接单 |
| 订单 | PUT | `/orders/{id}/complete` | 买家 | 确认完成 |
| 订单 | PUT | `/orders/{id}/cancel` | 订单参与者 | 取消订单 |
| 收藏 | POST/DELETE | `/favorites/{goodsId}` | USER/ADMIN | 收藏或取消收藏 |
| 收藏 | GET | `/favorites/my` | USER/ADMIN | 我的收藏 |
| 评价 | POST | `/reviews` | 已完成订单买家 | 发布真实交易评价 |
| 评价 | GET | `/reviews/goods/{goodsId}` | 公开 | 商品评价列表 |
| 聊天 | GET | `/messages/conversations` | USER/ADMIN | 会话列表 |
| 聊天 | GET | `/messages/conversation/{userId}` | USER/ADMIN | 消息历史 |
| 聊天 | GET | `/messages/contacts/{userId}` | USER/ADMIN | 联系人资料 |
| 管理 | GET | `/admin/users` | ADMIN | 用户管理列表 |
| 管理 | PUT | `/admin/users/{id}/status` | ADMIN | 启用/禁用用户 |
| 管理 | GET | `/admin/goods` | ADMIN | 商品审核列表 |
| 管理 | PUT | `/admin/goods/{id}/audit` | ADMIN | 审核商品 |
| 管理 | DELETE | `/admin/goods/{id}` | ADMIN | 删除违规商品 |
| 管理 | GET | `/admin/orders` | ADMIN | 订单管理列表 |
| 管理 | GET/POST | `/admin/categories` | ADMIN | 查询或创建分类 |
| 管理 | PUT/DELETE | `/admin/categories/{id}` | ADMIN | 修改或删除分类 |
| 管理 | GET | `/admin/reports` | ADMIN | 举报列表 |
| 管理 | PUT | `/admin/reports/{id}/handle` | ADMIN | 处理举报 |
| 管理 | GET | `/admin/statistics` | ADMIN | 核心数量统计 |
| 运维 | GET | `/actuator/health` | 公开 | 容器健康检查 |

## WebSocket

- 握手地址：`/api/ws`
- STOMP CONNECT 头：`Authorization: Bearer <JWT>`
- 发送：`/app/chat.send`
- 接收：`/user/queue/messages`
- 错误：`/user/queue/errors`

详细请求、响应和业务状态请参阅：

- [用户接口](api-user.md)
- [商品接口](api-goods.md)
- [订单接口](api-orders.md)
- [聊天接口](api-chat.md)
- [管理后台接口](api-admin.md)

## HTTP 状态码

| 状态码 | 含义 |
|---:|---|
| 200 | 查询或修改成功 |
| 201 | 资源创建成功 |
| 400 | 参数格式或业务前置条件错误 |
| 401 | 未认证、JWT 无效或账号被禁用 |
| 403 | 已认证但没有资源权限 |
| 404 | 资源或接口不存在 |
| 405 | HTTP 方法不支持 |
| 409 | 并发状态或数据库约束冲突 |
| 429 | Nginx 限流拒绝 |
| 500 | 未预期服务异常 |
| 503 | 数据服务暂时不可用 |
