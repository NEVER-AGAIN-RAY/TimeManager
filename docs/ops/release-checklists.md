# Release Checklists

## 发布前检查（Pre-release）

- [ ] `mvn -Dmaven.repo.local=.m2 -B test` 通过
- [ ] `.github/workflows/deploy.yml` 对应 Secrets/Vars 已配置
- [ ] 服务器 `.env` 完整且未包含占位密钥
- [ ] `scripts/cicd/preflight-check.sh <env> github` 通过
- [ ] 目标环境最近一次回滚演练成功且有留档

## 发布后检查（Post-release）

- [ ] Actions 中部署 job 成功
- [ ] `docker compose ps` 显示 app/postgres 均运行
- [ ] `${APP_URL}/actuator/health` 返回 `UP`
- [ ] 核心链路冒烟（至少：查询日程 + 一次微信调试命令）
- [ ] 更新 `CHANGELOG.md`
- [ ] 更新 `docs/known-issues.md`（状态与风险变化）
