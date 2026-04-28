#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
WECHAT_ID="${WECHAT_ID:-wx_001}"
OUTPUT_DIR="${OUTPUT_DIR:-docs/evidence/wechat-acceptance}"
RUN_24H="${RUN_24H:-false}"

echo "[wechat-acceptance] smoke test begin"
python3 scripts/wechat_acceptance_runner.py \
  --base-url "${BASE_URL}" \
  --wechat-id "${WECHAT_ID}" \
  --duration-minutes 10 \
  --interval-seconds 5 \
  --duplicate-every 5 \
  --disorder-every 7 \
  --output-dir "${OUTPUT_DIR}"
echo "[wechat-acceptance] smoke test passed"

if [[ "${RUN_24H}" != "true" ]]; then
  echo "[wechat-acceptance] skip 24h run (set RUN_24H=true to execute)"
  exit 0
fi

echo "[wechat-acceptance] 24h run begin"
python3 scripts/wechat_acceptance_runner.py \
  --base-url "${BASE_URL}" \
  --wechat-id "${WECHAT_ID}" \
  --duration-minutes 1440 \
  --interval-seconds 10 \
  --duplicate-every 6 \
  --disorder-every 9 \
  --output-dir "${OUTPUT_DIR}"
echo "[wechat-acceptance] 24h run passed"
