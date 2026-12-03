#!/usr/bin/env bash
# Compiles src/ into out/ and packages SmartCampusHub.jar.
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
find src -name "*.java" > sources.txt
javac --release 17 -Xlint:all -d out @sources.txt
jar --create --file SmartCampusHub.jar --main-class com.campus.hub.Main -C out .
echo "Built SmartCampusHub.jar"
