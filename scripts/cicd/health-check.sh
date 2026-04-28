#!/usr/bin/env bash
set -euo pipefail

APP_URL="${1:-}"
HEALTH_ENDPOINT="${APP_URL%/}/actuator/health"

if [[ -z "${APP_URL}" ]]; then
  echo "Usage: health-check.sh <app-url>"
  exit 1
fi

echo "[health-check] endpoint=${HEALTH_ENDPOINT}"

for i in {1..12}; do
  if curl --silent --show-error --fail "${HEALTH_ENDPOINT}" | grep -q "\"status\":\"UP\""; then
    echo "[health-check] service is UP"
    exit 0
  fi
  echo "[health-check] retry ${i}/12 ..."
  sleep 5
done

echo "[health-check] service is not healthy"
exit 1
