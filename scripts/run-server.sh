#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
if [[ ! -f build/mini-windows.jar ]]; then ./scripts/build.sh; fi
PORT="${PORT:-8080}" DATA_DIR="${DATA_DIR:-data}" java -jar build/mini-windows.jar server
