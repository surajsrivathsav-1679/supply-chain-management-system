#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA="$JAVA_HOME/bin/java"
elif [ -x "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/java" ]; then
    JAVA="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/java"
else
    JAVA="java"
fi

if [ ! -d out ] || [ -z "$(find out -name '*.class' -print -quit)" ]; then
    "$PROJECT_DIR/scripts/build.sh"
fi

exec "$JAVA" -cp "out:lib/*" supply.chain.management.Main
