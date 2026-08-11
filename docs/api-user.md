# 用户系统 API

## 通用约定

- 基础地址：`http://localhost:8080/api`
- 请求/响应类型：`application/json`
- 受保护接口使用请求头：`Authorization: Bearer <token>`
- JWT 默认有效期：7200 秒，可通过 `JWT_EXPIRATION` 调整
- JWT 密钥由 `JWT_SECRET` 注入，生产环境必须使用高强度随机值

通用响应：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": "2026-08-03T01:00:00Z",
  "requestId": "4d2f6a7e8c9b401bb4f08f42e4c243c8"
}
```

## 注册

`POST /api/auth/register`

兼容旧客户端的 `POST /api/user/register` 仍然可用。

```json
{
  "username": "student_01",
  "password": "Campus@123",
  "nickname": "小林",
  "school": "示例大学",
  "email": "student01@example.com"
}
```

约束：用户名为 4-32 位字母、数字或下划线；密码为 8-64 位；用户名和邮箱全局唯一。成功返回 HTTP `201` 和不含密码字段的用户资料。

## 登录

`POST /api/auth/login`

兼容旧客户端的 `POST /api/user/login` 仍然可用。

```json
{
  "username": "student_01",
  "password": "Campus@123"
}
```

成功响应数据：

```json
{
  "token": "eyJ...",
  "refreshToken": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "refreshExpiresIn": 604800,
  "user": {
    "id": "1980000000000000000",
    "username": "student_01",
    "nickname": "小林",
    "school": "示例大学",
    "email": "student01@example.com",
    "role": "USER"
  }
}
```

## 刷新令牌

`POST /api/auth/refresh`

```json
{ "refreshToken": "eyJ..." }
```

Refresh Token 在 Redis 中单次使用并轮换，成功后必须同时替换 access token 与 refresh token。

## 查询个人资料

`GET /api/user/info`

必须携带 Bearer Token。成功返回当前登录用户资料。

## 修改个人资料

`PUT /api/user/info`

```json
{
  "nickname": "新昵称",
  "school": "示例大学",
  "email": "student01@example.com",
  "avatarUrl": "https://example.com/avatar.png",
  "bio": "热爱循环利用"
}
```

用户名、角色、状态和密码不能通过该接口修改。

## 状态码

| HTTP 状态 | 含义 |
|---|---|
| 200 | 请求成功 |
| 201 | 注册成功 |
| 400 | 参数校验失败 |
| 401 | 未登录、Token 无效或登录凭证错误 |
| 403 | 权限不足 |
| 404 | 用户不存在 |
| 409 | 用户名或邮箱冲突 |
| 500 | 服务器内部错误 |

## 数据库升级

全新开发环境会按顺序执行 `database/init/01-create-database.sql` 和 `02-create-user-table.sql`。如果阶段 1 的 MySQL 数据卷已经存在，需手动执行新增脚本：

```bash
docker exec -i campus-market-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" campus_market' < database/init/02-create-user-table.sql
```
