#!/usr/bin/env bash
# Compiles src/ and test/ into out-test/ and runs every JUnit 5 test headless.
set -e
cd "$(dirname "$0")"
JUNIT=lib/junit-platform-console-standalone-1.10.2.jar
URL=https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
if [ ! -f "$JUNIT" ]; then
  mkdir -p lib
  echo "Downloading JUnit console launcher..."
  if command -v wget > /dev/null; then
    wget -q -O "$JUNIT" "$URL" || { rm -f "$JUNIT"; echo "ERROR: could not download $JUNIT (no network?)"; exit 1; }
  else
    # Fallback for shells without wget (for example Git Bash on Windows).
    curl -fsSL -o "$JUNIT" "$URL" || { rm -f "$JUNIT"; echo "ERROR: could not download $JUNIT (no network?)"; exit 1; }
  fi
fi
rm -rf out-test
mkdir -p out-test
find src test -name "*.java" > sources.txt
javac --release 17 -Xlint:all -cp "$JUNIT" -d out-test @sources.txt
java -Djava.awt.headless=true -jar "$JUNIT" execute --details=tree --class-path out-test --scan-class-path
