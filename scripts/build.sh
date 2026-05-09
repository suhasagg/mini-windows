#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
rm -rf build/classes build/mini-windows.jar
mkdir -p build/classes
find src/main/java -name '*.java' | sort > build/sources.txt
javac --release 17 -d build/classes @build/sources.txt
jar cfe build/mini-windows.jar com.example.miniwindows.Main -C build/classes .
echo "[PASS] Built build/mini-windows.jar"
