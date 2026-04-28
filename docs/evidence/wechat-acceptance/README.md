# Wechat 24h Acceptance Evidence

本目录用于归档 Step 4 验收证据，避免“跑过但无留痕”。

## 目录结构建议

- `report-*.json`：`scripts/wechat_acceptance_runner.py` 输出报告
- `samples-*.jsonl`：逐请求样本
- `health-*.jsonl`：健康快照
- `network-drill-notes.md`：3 次网络抖动注入记录
- `summary.md`：最终结论（是否通过）

## 执行命令

也可直接使用封装脚本（默认只跑 10 分钟冒烟）：

```bash
bash scripts/run_wechat_acceptance.sh
```

若要执行 24h 正式验收：

```bash
RUN_24H=true bash scripts/run_wechat_acceptance.sh
```

### 10 分钟冒烟

```bash
python3 scripts/wechat_acceptance_runner.py \
  --base-url http://127.0.0.1:8080 \
  --wechat-id wx_001 \
  --duration-minutes 10 \
  --interval-seconds 5 \
  --duplicate-every 5 \
  --disorder-every 7 \
  --output-dir docs/evidence/wechat-acceptance
```

### 24 小时正式验收

```bash
python3 scripts/wechat_acceptance_runner.py \
  --base-url http://127.0.0.1:8080 \
  --wechat-id wx_001 \
  --duration-minutes 1440 \
  --interval-seconds 10 \
  --duplicate-every 6 \
  --disorder-every 9 \
  --output-dir docs/evidence/wechat-acceptance
```

## 通过标准

- `all_passed = true`
- `silent_loss = 0`
- `duplicate_expected == duplicate_confirmed`
