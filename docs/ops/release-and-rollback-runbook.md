# Release and Rollback Runbook

本手册覆盖 Step 2（真实发布闭环）与 Step 3（回滚演练）。

## Step 2: 打通一次真实发布闭环（dev）

1. 完成前置检查（见 `deployment-preflight-checklist.md`）。
2. 触发 workflow：
   - `push main` 自动部署 dev，或
   - `workflow_dispatch` 手动选择 `target_env=dev`。
3. 在 Actions 中确认以下节点均成功：
   - `quality-gate`
   - `build-image`
   - `deploy-dev`（或 `deploy-manual`）
   - `Health check ...`
4. 在服务器确认容器状态：

```bash
cd "$DEPLOY_PATH"
docker compose -f docker-compose.server.yml --env-file .env ps
```

5. 确认健康检查：

```bash
curl -fsSL "${APP_URL%/}/actuator/health"
```

可选：在部署机执行一键演练脚本：

```bash
bash scripts/cicd/release_drill.sh dev "${APP_URL}"
```

## Step 3: 回滚演练（必须留证）

1. 在非生产环境执行一次失败演练（示例：设置不存在的镜像 tag）。
2. 确认自动回滚 job 或手动回滚：

```bash
cd "$DEPLOY_PATH"
bash scripts/cicd/rollback.sh dev "drill-failed-sha"
```

3. 验证回滚结果：
   - `docker compose ps` 中 app 容器恢复为旧镜像。
   - `/actuator/health` 返回 `UP`。
4. 记录以下演练证据到 `docs/evidence/release-drills/`：
   - 演练时间
   - 失败原因
   - 回滚耗时
   - 恢复验证结果

## 发布门禁（prod）

- 未完成一次有效回滚演练，不允许发布 prod。
- 健康检查失败必须先修复，禁止强行发布。
