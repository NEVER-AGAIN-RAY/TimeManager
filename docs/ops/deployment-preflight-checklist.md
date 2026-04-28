# Deployment Preflight Checklist

本清单用于上线前的环境与凭据检查，执行顺序与 CI/CD 工作流一致。

## 1) GitHub Secrets（Repository 或 Environment 级）

- `DEPLOY_HOST`
- `DEPLOY_USER`
- `DEPLOY_PORT`
- `DEPLOY_SSH_KEY`
- `GHCR_TOKEN`
- `GHCR_USERNAME`

## 2) GitHub Variables（Environment 级）

- `DEPLOY_PATH`
- `APP_URL`（示例：`https://time-agent.example.com`）

## 3) 服务器 `.env` 必填项

参考 [`deploy/.env.server.example`](../../deploy/.env.server.example)：

- `SPRING_PROFILES_ACTIVE`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `TIME_AGENT_AI_PROVIDER_NAME`
- `TIME_AGENT_AI_BASE_URL`
- `TIME_AGENT_AI_API_KEY`
- `TIME_AGENT_CHAT_MODEL`
- `TIME_AGENT_IMAGE`
- `POSTGRES_DB`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`

## 4) 自动校验命令

### 本地/CI 变量快速校验

```bash
bash scripts/cicd/preflight-check.sh dev github
```

### 服务器运行时校验

在部署目录执行：

```bash
bash scripts/cicd/preflight-check.sh dev runtime
```

## 5) 仓库卫生要求

- `.jdks/`、`target/`、`tmp/` 不进入 Git。
- 不提交任何真实密钥到仓库（`.env` 仅本地使用）。
