# Docker 配置

- `docker-compose.dev.yml`：仅启动本地 MySQL 与 Redis。
- `docker-compose.prod.yml`：构建并启动 MySQL、Redis、Spring Boot、Vue/Nginx 完整栈。
- `backend.Dockerfile`：Maven + JRE 多阶段构建，以非 root 用户运行。
- `frontend.Dockerfile`：Node + Nginx 多阶段构建。
- `nginx/`：SPA、API、WebSocket、限流、安全头和静态缓存配置。

开发环境：

```bash
docker compose --env-file .env -f docker/docker-compose.dev.yml up -d
```

生产环境：

```bash
cp .env.production.example .env.production
docker compose --env-file .env.production -f docker/docker-compose.prod.yml up -d --build
```

完整步骤见 [生产部署教程](../docs/deployment.md)。
