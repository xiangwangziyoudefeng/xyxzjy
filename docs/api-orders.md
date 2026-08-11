# 订单模块 API

## 订单状态机

```text
WAIT_CONFIRM --卖家确认--> TRADING --买家确认完成--> FINISHED
      |                     |
      +------取消----------+------取消-----------> CANCEL
```

- `WAIT_CONFIRM`：订单已创建，商品已被原子占用，等待卖家确认。
- `TRADING`：卖家已确认，买卖双方线下完成交付。
- `FINISHED`：买家确认交易完成，商品状态变为 `SOLD`。
- `CANCEL`：订单取消，商品从 `RESERVED` 恢复为 `ON_SALE`。
- `FINISHED` 和 `CANCEL` 是终态，不能继续变更。

完成后的订单允许买家发布一次 1-5 星真实交易评价。

## 创建订单

`POST /api/orders/create`

兼容入口 `POST /api/orders` 继续可用。

需要买家登录：

```json
{
  "goodsId": "2084000000000000001"
}
```

成功返回 HTTP `201` 和 `WAIT_CONFIRM` 订单。不能购买自己的商品；商品已被购买、预订、下架或删除时返回 HTTP `409`。

## 查询订单列表

买家订单：`GET /api/orders/my`

卖家订单：`GET /api/orders/seller`

兼容入口 `GET /api/orders?role=BUYER|SELLER` 继续可用。

查询参数：

| 参数 | 必填 | 默认值 | 说明 |
|---|---:|---:|---|
| `page` | 否 | 1 | 页码 |
| `size` | 否 | 20 | 每页 1-100 条 |
| `role` | 否 | BUYER | `BUYER` 查询买到的，`SELLER` 查询卖出的 |
| `status` | 否 | - | 按订单状态筛选 |

接口只返回当前登录用户参与的订单。

## 查询订单详情

`GET /api/orders/{id}`

只有订单买家或卖家可以访问，其他用户返回 HTTP `403`。订单保存商品标题、封面和金额快照，即使商品不再公开展示，历史订单仍可完整查看。

## 修改订单状态

- 卖家确认：`PUT /api/orders/{id}/confirm`
- 买家完成：`PUT /api/orders/{id}/complete`
- 买卖双方取消：`PUT /api/orders/{id}/cancel`

兼容的通用状态入口：

`PUT /api/orders/{id}/status`

```json
{
  "status": "TRADING"
}
```

权限规则：

| 当前状态 | 目标状态 | 操作者 |
|---|---|---|
| WAIT_CONFIRM | TRADING | 仅卖家 |
| WAIT_CONFIRM | CANCEL | 买家或卖家 |
| TRADING | FINISHED | 仅买家 |
| TRADING | CANCEL | 买家或卖家 |

非法跳转或并发状态已变化返回 HTTP `409`。

## 事务安全

- 创建订单、占用商品和订单快照写入位于同一 `@Transactional` 事务。
- 商品占用采用 `UPDATE ... WHERE status = 'ON_SALE'` 条件更新，只有一个并发买家能够成功。
- 状态变更采用当前状态作为更新条件，防止重复确认和并发覆盖。
- 完成订单与商品转为 `SOLD` 位于同一事务。
- 取消订单与商品恢复 `ON_SALE` 位于同一事务。
- 商品被占用后，卖家不能并发修改或删除该商品。

## 数据库升级

已有数据卷需从项目根目录执行：

```bash
docker exec -i campus-market-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" campus_market' < database/init/04-create-orders-table.sql
```

收藏和评价表由 `database/init/10-create-favorite-and-review-tables.sql` 创建。

## 收藏接口

- `POST /api/favorites/{goodsId}`：收藏在售商品
- `DELETE /api/favorites/{goodsId}`：取消收藏
- `GET /api/favorites/{goodsId}/status`：查询当前用户收藏状态
- `GET /api/favorites/my?page=1&size=12`：我的收藏

## 评价接口

- `POST /api/reviews`：已完成订单的买家发布评价
- `GET /api/reviews/goods/{goodsId}`：商品真实交易评价
- `GET /api/reviews/user/{userId}`：卖家收到的评价

评价请求：

```json
{
  "orderId": "2084000000000000001",
  "rating": 5,
  "content": "商品符合描述，沟通顺畅"
}
```
