# Campus Market 生产部署教程

## 1. 服务器要求

- Linux x86_64/ARM64
- Docker Engine 24+
- Docker Compose v2.20+
- 建议最低 2 核 CPU、4 GB 内存、40 GB SSD
- 生产域名及 HTTPS 证书
- 只向公网开放 80/443；MySQL、Redis、MinIO、Backend 和前端静态服务不映射宿主机端口

## 2. 准备代码与环境变量

```bash
git clone <repository-url> campus-market
cd campus-market
cp .env.production.example .env.production
chmod 600 .env.production
```

生成随机密钥，不要沿用示例值：

```bash
openssl rand -base64 48
```

分别填写 `MYSQL_ROOT_PASSWORD`、`DB_PASSWORD`、`REDIS_PASSWORD`、`MINIO_ROOT_USER`、`MINIO_ROOT_PASSWORD`、`JWT_SECRET`，并将 `PUBLIC_ORIGIN` 设置为完整 HTTPS 来源，例如 `https://market.example.edu`。

## 3. 部署前验证

```bash
cd backend
mvn -B clean test
cd ../frontend
npm ci
npm run build
cd ..
docker compose --env-file .env.production -f docker/docker-compose.prod.yml config
```

## 4. 构建并启动

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml build --pull
docker compose --env-file .env.production -f docker/docker-compose.prod.yml up -d
docker compose --env-file .env.production -f docker/docker-compose.prod.yml ps
```

首次创建 MySQL 数据卷时，会按文件名顺序执行生产迁移 `01` 至 `07`、`10` 和 `11`；开发种子 `08`、`09` 不会挂载。已有数据卷不会重放脚本，升级时必须先备份，再只执行新增迁移。

## 5. 健康检查

```bash
curl --fail http://127.0.0.1/healthz
curl --fail http://127.0.0.1/api/actuator/health
docker compose --env-file .env.production -f docker/docker-compose.prod.yml logs --tail=100 backend
docker compose --env-file .env.production -f docker/docker-compose.prod.yml exec minio curl --fail http://localhost:9000/minio/health/live
```

健康接口应返回 `{"status":"UP"}`。API 响应头会返回 `X-Request-ID`，可用它关联 Nginx 和 Spring Boot 日志。

## 6. 初始化管理员

先通过页面注册专用账号，再进入 MySQL 容器：

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml exec mysql \
  mysql -u root -p campus_market
```

执行：

```sql
UPDATE `user`
SET `role` = 'ADMIN', `update_time` = CURRENT_TIMESTAMP
WHERE `username` = 'your_admin_username' AND `deleted` = 0;
```

退出后重新登录管理员账号。

## 7. HTTPS

仓库内 Nginx 容器监听 HTTP 80，适合放在云负载均衡、校园网关或宿主机 HTTPS 反向代理之后。生产环境必须完成：

- TLS 1.2/1.3 终止和证书自动续期
- HTTP 到 HTTPS 强制跳转
- 将 `PUBLIC_ORIGIN` 配置为 HTTPS 来源
- 边缘代理将 `X-Forwarded-Proto`、`X-Forwarded-For` 传入容器

如果直接在该 Nginx 上终止 TLS，应挂载证书并增加 `listen 443 ssl http2`、证书路径和 HSTS。证书不得提交到仓库。

## 8. 日志与监控

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml logs -f frontend backend
docker stats
```

- 容器日志已启用单文件 10 MB、保留 5 个文件的轮转策略。
- Spring 日志包含 `requestId`、线程、Logger 和结构化键值，写入 `backend_logs` 卷并按日期和大小切割压缩。
- MySQL 开启 1 秒慢查询日志。
- 建议生产接入 Prometheus/Grafana、集中日志平台和错误告警。

## 9. 备份与恢复

每日备份示例：

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml exec -T mysql \
  mysqldump -u root -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines campus_market \
  | gzip > campus_market_$(date +%F_%H%M).sql.gz
```

同时备份 `minio_prod_data` 中的商品原图，并校验 MySQL `goods_image` 相对 URL 与对象一致性。备份文件应加密并复制到异地存储。恢复前停止写流量，并在独立环境演练恢复流程。Redis 只用于缓存和在线状态，不作为业务数据唯一来源。

## 10. 升级与回滚

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml build --pull
docker compose --env-file .env.production -f docker/docker-compose.prod.yml up -d --remove-orphans
```

升级步骤：数据库备份 → 执行新增 SQL → 构建镜像 → 滚动替换 → 健康检查 → 冒烟测试。应用镜像可回滚到旧版本；数据库迁移必须准备对应的向前修复方案，不应直接删除生产数据。

## 11. 停止服务

```bash
docker compose --env-file .env.production -f docker/docker-compose.prod.yml down
```

不要使用 `down -v`，它会删除 MySQL 与 Redis 数据卷。
