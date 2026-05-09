#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
./scripts/build.sh
DATA_DIR="${DATA_DIR:-data-demo}"
rm -rf "$DATA_DIR"
{
  echo "ver"
  echo "mkdir C:\\Demo"
  echo "cd C:\\Demo"
  echo "echo hello mini windows > hello.txt"
  echo "type hello.txt"
  echo "useradd suhas admin"
  echo "users"
  echo "reg set HKCU\\Software\\Demo Enabled true"
  echo "reg query HKCU\\Software\\Demo"
  echo "winget update"
  echo "winget install git"
  echo "winget list"
  echo "sc start spooler"
  echo "tasklist"
  echo "tree C:\\Demo"
  echo "save"
  echo "exit"
} | DATA_DIR="$DATA_DIR" java -jar build/mini-windows.jar shell
