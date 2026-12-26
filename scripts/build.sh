#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
elif [ -x "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javac" ]; then
    JAVAC="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javac"
else
    JAVAC="javac"
fi

mkdir -p out
find src -name '*.java' > out/sources.txt
echo "Compiling $(wc -l < out/sources.txt | tr -d ' ') Java source files..."
"$JAVAC" -encoding UTF-8 -cp "lib/*" -d out @out/sources.txt
rm -f out/sources.txt
echo "Build successful! Compiled classes are in: $PROJECT_DIR/out"
