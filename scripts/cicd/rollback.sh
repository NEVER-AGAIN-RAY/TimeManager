#!/usr/bin/env bash
set -euo pipefail

TARGET_ENV="${1:-}"
FAILED_SHA="${2:-unknown}"
DEPLOY_PATH="${DEPLOY_PATH:-$PWD}"

if [[ -z "${TARGET_ENV}" ]]; then
  echo "Usage: rollback.sh <dev|staging|prod> [failed-sha]"
  exit 1
fi

PREVIOUS_FILE="${DEPLOY_PATH}/.deploy-previous-image-${TARGET_ENV}"
COMPOSE_FILE="${DEPLOY_PATH}/docker-compose.server.yml"
ENV_FILE="${DEPLOY_PATH}/.env"

if [[ ! -f "${PREVIOUS_FILE}" ]]; then
  echo "[rollback] no previous image record found for ${TARGET_ENV}, skip rollback."
  exit 0
fi

PREVIOUS_IMAGE="$(cat "${PREVIOUS_FILE}")"
if [[ -z "${PREVIOUS_IMAGE}" ]]; then
  echo "[rollback] previous image record is empty, skip."
  exit 0
fi

echo "[rollback] env=${TARGET_ENV} failed_sha=${FAILED_SHA} rollback_image=${PREVIOUS_IMAGE}"
export TIME_AGENT_IMAGE="${PREVIOUS_IMAGE}"
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" pull app
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" up -d
