#!/usr/bin/env bash

set -euo pipefail

# One-command end-of-day sync:
# - stage all changes
# - commit with provided or generated message
# - push local main to origin/main with local priority

COMMIT_MSG="${1:-chore(eod): end-of-day sync $(date '+%Y-%m-%d %H:%M')}"
TARGET_BRANCH="${2:-main}"
FORCE_PUSH="${FORCE_PUSH:-false}"

if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Error: current directory is not a git repository."
  exit 1
fi

CURRENT_BRANCH="$(git branch --show-current)"
if [[ -z "${CURRENT_BRANCH}" ]]; then
  echo "Error: detached HEAD is not supported. Checkout a branch first."
  exit 1
fi

if [[ "${CURRENT_BRANCH}" != "${TARGET_BRANCH}" ]]; then
  echo "Switching branch: ${CURRENT_BRANCH} -> ${TARGET_BRANCH}"
  git checkout "${TARGET_BRANCH}"
fi

git add -A

if git diff --cached --quiet; then
  echo "No local changes to commit."
else
  git commit -m "${COMMIT_MSG}"
fi

if [[ "${FORCE_PUSH}" == "true" ]]; then
  git push --force-with-lease origin "${TARGET_BRANCH}"
else
  git push origin "${TARGET_BRANCH}"
fi

echo "Done: local '${TARGET_BRANCH}' has been synced to origin/${TARGET_BRANCH}."
