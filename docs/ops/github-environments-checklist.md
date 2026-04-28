# GitHub Environments Checklist

本清单用于配置 `dev / staging / prod` 三套环境，避免变量缺失导致部署中断。

## 1. 统一约定

- 仓库级（Repository Secrets）仅放通用值。
- 环境级（Environment Secrets / Vars）放与环境强绑定的值。
- 每次修改后，手动触发一次 `workflow_dispatch` 校验。

## 2. 必填项总览

### Secrets

- `DEPLOY_HOST`
- `DEPLOY_USER`
- `DEPLOY_PORT`
- `DEPLOY_SSH_KEY`
- `GHCR_TOKEN`
- `GHCR_USERNAME`

### Vars

- `DEPLOY_PATH`
- `APP_URL`

## 3. dev 环境（Environment: `dev`）

### Secrets（dev）

- `DEPLOY_HOST=`
- `DEPLOY_USER=`
- `DEPLOY_PORT=22`
- `DEPLOY_SSH_KEY=-----BEGIN...`
- `GHCR_TOKEN=`
- `GHCR_USERNAME=`

### Vars（dev）

- `DEPLOY_PATH=/opt/time-agent/dev`
- `APP_URL=https://dev.time-agent.example.com`

## 4. staging 环境（Environment: `staging`）

### Secrets（staging）

- `DEPLOY_HOST=`
- `DEPLOY_USER=`
- `DEPLOY_PORT=22`
- `DEPLOY_SSH_KEY=-----BEGIN...`
- `GHCR_TOKEN=`
- `GHCR_USERNAME=`

### Vars（staging）

- `DEPLOY_PATH=/opt/time-agent/staging`
- `APP_URL=https://staging.time-agent.example.com`

## 5. prod 环境（Environment: `prod`）

### Secrets（prod）

- `DEPLOY_HOST=`
- `DEPLOY_USER=`
- `DEPLOY_PORT=22`
- `DEPLOY_SSH_KEY=-----BEGIN...`
- `GHCR_TOKEN=`
- `GHCR_USERNAME=`

### Vars（prod）

- `DEPLOY_PATH=/opt/time-agent/prod`
- `APP_URL=https://time-agent.example.com`

## 6. 配置完成后验证

1. 进入 Actions，执行 `workflow_dispatch`。
2. 选择 `target_env=dev` 先验证。
3. 观察 `Preflight checks for selected environment` 步骤是否通过。
4. 通过后再推广到 `staging` 与 `prod`。