# Release Drill Evidence

本目录用于归档发布闭环与回滚演练证据。

建议每次演练新增一个日期目录，例如 `2026-04-27-dev/`，包含：

- `actions-screenshots/`（可选）
- `deploy-log.txt`
- `rollback-log.txt`
- `health-check.txt`
- `summary.md`

`summary.md` 最少包含：

1. 演练时间与环境
2. 失败注入方式
3. 回滚耗时
4. 恢复验证结论
