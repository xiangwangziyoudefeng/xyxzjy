# 即时聊天接口

聊天采用原生 WebSocket + STOMP。所有连接均使用阶段 2 签发的 JWT，消息先在数据库事务中保存，事务提交成功后才向在线接收方推送；离线用户重新进入会话时通过历史接口读取消息。

## WebSocket 协议

- 连接地址：`ws://localhost:8080/api/ws`
- STOMP CONNECT 请求头：`Authorization: Bearer <JWT>`
- 客户端发送地址：`/app/chat.send`
- 用户消息订阅：`/user/queue/messages`
- 用户错误订阅：`/user/queue/errors`

发送消息：

```json
{
  "receiverId": "2083980869617713153",
  "content": "你好，我想咨询这件商品"
}
```

收到消息：

```json
{
  "id": "2083980871559675906",
  "senderId": "2083980868388782081",
  "receiverId": "2083980869617713153",
  "content": "你好，我想咨询这件商品",
  "createTime": "2026-08-03T02:19:41.500"
}
```

说明：发送方页面采用乐观更新，服务端只向接收方实时推送。发送失败时客户端会提示并重新加载持久化记录。

## REST 接口

以下接口均需请求头 `Authorization: Bearer <JWT>`。

### 会话列表

`GET /api/messages/conversations`

返回当前用户每个联系人及其最后一条消息，并包含联系人在线状态。

### 会话历史

`GET /api/messages/conversation/{userId}?page=1&size=50`

按页查询与指定用户的双向聊天记录。单页记录按时间正序返回，便于聊天窗口直接渲染。

### 联系人信息

`GET /api/messages/contacts/{userId}`

用于从商品详情首次发起聊天时加载卖家昵称、学校及在线状态。

## 校验规则

- 接收用户必须存在且处于启用状态。
- 不允许给自己发送消息。
- 消息不能为空，最大长度为 1000 个字符。
- 发送者 ID 始终取自已认证连接，客户端不能伪造。

