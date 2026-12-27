#!/bin/bash
# 할 일 보기와 옮기기. 쓰는 법은 scripts/backlog.py의 맨 위, 규칙은 docs/backlog.md
set -euo pipefail
cd "$(dirname "$0")/.."
exec python3 scripts/backlog.py "$@"
