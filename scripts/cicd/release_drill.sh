#!/usr/bin/env bash
set -euo pipefail

TARGET_ENV="${1:-dev}"
APP_URL="${2:-}"
DEPLOY_PATH="${DEPLOY_PATH:-$PWD}"
FAILED_SHA="${3:-drill-failed-sha}"

if [[ -z "${APP_URL}" ]]; then
  echo "Usage: release_drill.sh <dev|staging|prod> <app-url> [failed-sha]"
  exit 1
fi

case "${TARGET_ENV}" in
  dev|staging|prod) ;;
  *)
    echo "Unsupported environment: ${TARGET_ENV}"
    exit 1
    ;;
esac

echo "[drill] start release drill env=${TARGET_ENV} path=${DEPLOY_PATH}"
cd "${DEPLOY_PATH}"

echo "[drill] simulate rollback execution"
bash scripts/cicd/rollback.sh "${TARGET_ENV}" "${FAILED_SHA}"

echo "[drill] verify health after rollback"
bash scripts/cicd/health-check.sh "${APP_URL}"

echo "[drill] completed successfully"
