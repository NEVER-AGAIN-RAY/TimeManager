#!/usr/bin/env bash
set -euo pipefail

TARGET_ENV="${1:-}"
IMAGE_TAG="${2:-}"
DEPLOY_PATH="${DEPLOY_PATH:-$PWD}"

if [[ -z "${TARGET_ENV}" || -z "${IMAGE_TAG}" ]]; then
  echo "Usage: deploy.sh <dev|staging|prod> <image-tag>"
  exit 1
fi

case "${TARGET_ENV}" in
  dev|staging|prod) ;;
  *)
    echo "Unsupported environment: ${TARGET_ENV}"
    exit 1
    ;;
esac

COMPOSE_FILE="${DEPLOY_PATH}/docker-compose.server.yml"
ENV_FILE="${DEPLOY_PATH}/.env"
CURRENT_FILE="${DEPLOY_PATH}/.deploy-current-image-${TARGET_ENV}"
PREVIOUS_FILE="${DEPLOY_PATH}/.deploy-previous-image-${TARGET_ENV}"

if [[ ! -f "${COMPOSE_FILE}" ]]; then
  echo "[deploy] missing compose file: ${COMPOSE_FILE}"
  exit 1
fi

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "[deploy] missing env file: ${ENV_FILE}"
  exit 1
fi

if [[ -f "${CURRENT_FILE}" ]]; then
  cp "${CURRENT_FILE}" "${PREVIOUS_FILE}"
fi

echo "[deploy] env=${TARGET_ENV} image=${IMAGE_TAG} path=${DEPLOY_PATH}"
export TIME_AGENT_IMAGE="${IMAGE_TAG}"

if [[ -x "${DEPLOY_PATH}/scripts/cicd/preflight-check.sh" ]]; then
  (
    cd "${DEPLOY_PATH}"
    bash scripts/cicd/preflight-check.sh "${TARGET_ENV}" runtime
  )
fi

docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" pull app
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" up -d
echo "${IMAGE_TAG}" > "${CURRENT_FILE}"
