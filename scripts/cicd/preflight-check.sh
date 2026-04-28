#!/usr/bin/env bash
set -euo pipefail

ENVIRONMENT="${1:-dev}"
MODE="${2:-runtime}"

case "${ENVIRONMENT}" in
  dev|staging|prod) ;;
  *)
    echo "[preflight] unsupported environment: ${ENVIRONMENT}"
    exit 1
    ;;
esac

case "${MODE}" in
  runtime|github) ;;
  *)
    echo "[preflight] unsupported mode: ${MODE} (expected runtime|github)"
    exit 1
    ;;
esac

required_runtime_vars=(
  "TIME_AGENT_IMAGE"
  "POSTGRES_PASSWORD"
  "SPRING_DATASOURCE_PASSWORD"
  "TIME_AGENT_AI_API_KEY"
  "TIME_AGENT_CHAT_MODEL"
  "TIME_AGENT_AI_BASE_URL"
)

required_github_vars=(
  "DEPLOY_HOST"
  "DEPLOY_USER"
  "DEPLOY_PORT"
  "DEPLOY_SSH_KEY"
  "GHCR_TOKEN"
  "GHCR_USERNAME"
  "DEPLOY_PATH"
  "APP_URL"
)

missing=()

check_vars() {
  local var_name
  for var_name in "$@"; do
    if [[ -z "${!var_name:-}" ]]; then
      missing+=("${var_name}")
    fi
  done
}

if [[ "${MODE}" == "runtime" ]]; then
  check_vars "${required_runtime_vars[@]}"
else
  check_vars "${required_github_vars[@]}"
fi

if (( ${#missing[@]} > 0 )); then
  printf '[preflight] missing required variables for %s (%s): %s\n' \
    "${ENVIRONMENT}" "${MODE}" "$(IFS=,; echo "${missing[*]}")"
  exit 1
fi

if [[ "${MODE}" == "runtime" ]]; then
  if [[ ! -f ".env" ]]; then
    echo "[preflight] missing .env file in deployment directory"
    exit 1
  fi
  if [[ ! -f "docker-compose.server.yml" ]]; then
    echo "[preflight] missing docker-compose.server.yml in deployment directory"
    exit 1
  fi
fi

echo "[preflight] ${ENVIRONMENT} (${MODE}) passed"
