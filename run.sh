#!/usr/bin/env bash
# Runs the application from the project root so data/ and exports/ are created here.
set -e
cd "$(dirname "$0")"
java -jar SmartCampusHub.jar
