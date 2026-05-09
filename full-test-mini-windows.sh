#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
if [[ -d "$ROOT/scripts" && -f "$ROOT/scripts/full-test.sh" ]]; then
  exec "$ROOT/scripts/full-test.sh" "$@"
fi
echo "[FAIL] Run this script from the mini-windows-java repository root" >&2
exit 1
