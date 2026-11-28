#!/bin/sh
# Compile the Sacred Arts core (pure JDK, no dependencies).
set -e
cd "$(dirname "$0")"
if command -v javac >/dev/null 2>&1; then
  JAVAC=javac
elif [ -x "$JAVA_HOME/bin/javac" ]; then
  JAVAC="$JAVA_HOME/bin/javac"
else
  echo "javac not found: put a JDK 17+ on PATH or set JAVA_HOME" >&2
  exit 1
fi
mkdir -p out
find src -name '*.java' > out/sources.txt
"$JAVAC" -encoding UTF-8 -d out @out/sources.txt
echo "compiled OK -> out/"
