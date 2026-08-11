# 商品中心 API

## 通用约定

- 基础地址：`http://localhost:8080/api`
- 商品、用户和分类 ID 均以字符串返回
- 写操作使用请求头：`Authorization: Bearer <token>`
- 图片字段保存本站上传接口返回的相对 URL，也兼容 HTTP/HTTPS 图片 URL

## 图片上传

`POST /api/upload/image`

需要登录，使用 `multipart/form-data`，文件字段名为 `file`。支持 JPG、PNG、WebP、GIF，最大 5MB，并校验文件签名。可选查询参数 `goodsId`；传入时会校验当前用户为商品卖家，并将图片追加到 `goods_image` 表。

```json
{ "code": 200, "data": { "url": "/storage/campus-market/goods/2026/08/uuid.png" } }
```

本地存储仍返回 `/uploads/uuid.png`；Docker full profile 与生产环境使用 MinIO。数据库始终只保存相对 URL。原接口 `POST /api/files/images` 保留兼容。

## 分类列表

`GET /api/categories`

无需登录，返回当前启用的商品分类。

## 发布商品

`POST /api/goods`

需要登录。请求示例：

```json
{
  "title": "Java 17 编程教材",
  "description": "九成新，适合课程学习",
  "price": 39.90,
  "categoryId": "2",
  "images": [
    "https://example.com/book-front.jpg",
    "https://example.com/book-back.jpg"
  ]
}
```

约束：标题 2-100 字符，描述不超过 2000 字符，价格大于 0 且最多两位小数，图片 1-9 张。成功返回 HTTP `201`，新商品状态为 `PENDING`，管理员审核通过后进入公开列表。

## 商品列表

`GET /api/goods/list`

查询参数：

| 参数 | 必填 | 默认值 | 说明 |
|---|---:|---:|---|
| `page` | 否 | 1 | 页码，从 1 开始 |
| `size` | 否 | 20 | 每页 1-100 条 |
| `categoryId` | 否 | - | 分类精确筛选 |
| `keyword` | 否 | - | 匹配标题或描述，最多 50 字符 |
| `sort` | 否 | `newest` | `newest`、`price_asc`、`price_desc` |

分页响应数据：

```json
{
  "records": [],
  "total": 0,
  "page": 1,
  "size": 20,
  "pages": 0
}
```

## 我的商品

`GET /api/goods/my`

需要登录，分页与搜索参数同公开列表；返回当前用户发布的全部未删除商品及审核/交易状态。

## 商品详情

`GET /api/goods/{id}`

无需登录。每次成功访问使用数据库原子更新将浏览次数加一。返回完整图片列表、分类和公开卖家信息。

## 修改商品

`PUT /api/goods/{id}`

需要登录且只能修改本人发布的商品。请求字段和发布接口一致；图片列表会在同一事务内整体替换。修改后商品重新进入 `PENDING` 审核状态。

## 删除商品

`DELETE /api/goods/{id}`

需要登录且只能删除本人发布的商品。商品采用逻辑删除，删除后不再出现在列表或详情中。

## 主要状态码

| HTTP 状态 | 含义 |
|---|---|
| 200 | 查询、修改或删除成功 |
| 201 | 商品发布成功 |
| 400 | 参数错误或分类不可用 |
| 401 | 未登录或 Token 无效 |
| 403 | 尝试管理他人商品 |
| 404 | 商品不存在或已删除 |

## 数据库升级

全新数据卷会自动执行初始化脚本。已有数据卷需依次应用商品表与管理后台迁移，其中 `06-create-report-table.sql` 会把新商品默认状态调整为待审核：

```bash
docker exec -i campus-market-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" campus_market' < database/init/03-create-goods-tables.sql
docker exec -i campus-market-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" campus_market' < database/init/06-create-report-table.sql
```
