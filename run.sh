#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
    echo "[ERROR] javac not found. Install JDK 17+ and add it to PATH."
    exit 1
fi

mkdir -p bin
javac --release 17 -encoding UTF-8 -d bin src/*.java
java -cp bin Main
