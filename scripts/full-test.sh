#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
PORT="${PORT:-18187}"
DATA_DIR="${DATA_DIR:-build/full-test-data}"
SERVER_LOG="build/full-test-server.log"
SERVER_PID=""

pass() { echo "[PASS] $1"; }
info() { echo "[INFO] $1"; }
fail() { echo "[FAIL] $1"; exit 1; }
cleanup() {
  if [[ -n "${SERVER_PID}" ]] && kill -0 "$SERVER_PID" >/dev/null 2>&1; then
    kill "$SERVER_PID" >/dev/null 2>&1 || true
    wait "$SERVER_PID" >/dev/null 2>&1 || true
  fi
}
trap cleanup EXIT

assert_contains() {
  local text="$1"
  local needle="$2"
  local label="$3"
  if [[ "$text" != *"$needle"* ]]; then
    echo "$text"
    fail "$label expected to contain '$needle'"
  fi
  pass "$label"
}

http_post() {
  local command="$1"
  curl -s -X POST "http://localhost:${PORT}/exec" --data "$command"
}

info "Checking Java versions"
java -version
javac -version
pass "Java is available"

info "Running unit tests"
./scripts/test.sh
pass "Unit tests passed"

info "Starting HTTP server"
rm -rf "$DATA_DIR"
mkdir -p build
PORT="$PORT" DATA_DIR="$DATA_DIR" java -jar build/mini-windows.jar server > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!
for i in {1..40}; do
  if curl -s "http://localhost:${PORT}/health" >/dev/null 2>&1; then break; fi
  sleep 0.25
done
health="$(curl -s "http://localhost:${PORT}/health")"
assert_contains "$health" "UP" "HTTP health"

out="$(http_post 'ver')"
assert_contains "$out" "Mini Windows" "ver over HTTP"

http_post 'mkdir C:\\QA' >/dev/null
http_post 'cd C:\\QA' >/dev/null
http_post 'echo hello from http > note.txt' >/dev/null
out="$(http_post 'type note.txt')"
assert_contains "$out" "hello from http" "file write/read over HTTP"

out="$(http_post 'dir')"
assert_contains "$out" "note.txt" "dir over HTTP"

http_post 'copy note.txt note-copy.txt' >/dev/null
http_post 'move note-copy.txt moved.txt' >/dev/null
out="$(http_post 'tree C:\\QA')"
assert_contains "$out" "moved.txt" "copy/move/tree over HTTP"

http_post 'attrib +readonly moved.txt' >/dev/null
out="$(http_post 'del moved.txt')"
assert_contains "$out" "read-only" "readonly protection"
http_post 'attrib -readonly moved.txt' >/dev/null
http_post 'del moved.txt' >/dev/null
out="$(http_post 'dir')"
if [[ "$out" == *"moved.txt"* ]]; then fail "delete after readonly removal"; fi
pass "delete after readonly removal"

http_post 'useradd bob admin' >/dev/null
http_post 'su bob' >/dev/null
out="$(http_post 'whoami')"
assert_contains "$out" "bob" "user management"

http_post 'reg set HKCU\\Software\\QA Enabled true' >/dev/null
out="$(http_post 'reg get HKCU\\Software\\QA Enabled')"
assert_contains "$out" "true" "registry set/get"

out="$(http_post 'sc start spooler')"
assert_contains "$out" "RUNNING" "service start"
out="$(http_post 'sc query spooler')"
assert_contains "$out" "RUNNING" "service query"

http_post 'winget update' >/dev/null
out="$(http_post 'winget search git')"
assert_contains "$out" "git" "package search"
http_post 'winget install git' >/dev/null
out="$(http_post 'winget list')"
assert_contains "$out" "git" "package install/list"

out="$(http_post 'start notepad.exe')"
assert_contains "$out" "pid=" "process start"
out="$(http_post 'tasklist')"
assert_contains "$out" "notepad.exe" "tasklist"

fs="$(curl -s "http://localhost:${PORT}/fs?path=C:%5CQA%5Cnote.txt")"
assert_contains "$fs" "hello from http" "HTTP fs file endpoint"

stats="$(curl -s "http://localhost:${PORT}/stats")"
assert_contains "$stats" "filesystem" "HTTP stats endpoint"

http_post 'save' >/dev/null
cleanup
SERVER_PID=""

info "Restarting server to verify persistence"
PORT="$PORT" DATA_DIR="$DATA_DIR" java -jar build/mini-windows.jar server > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!
for i in {1..40}; do
  if curl -s "http://localhost:${PORT}/health" >/dev/null 2>&1; then break; fi
  sleep 0.25
done
out="$(curl -s -X POST "http://localhost:${PORT}/exec" --data 'type C:\\QA\\note.txt')"
assert_contains "$out" "hello from http" "persistence after restart"

bad="$(curl -s -X POST "http://localhost:${PORT}/exec" --data 'unknown-command')"
assert_contains "$bad" "Unknown command" "invalid command handling"

echo "[PASS] FULL MINI-WINDOWS TEST SUITE PASSED"
