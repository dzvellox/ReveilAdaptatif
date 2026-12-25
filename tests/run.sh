#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -d "$out" app/src/main/java/fr/reveiladaptatif/CalendarEngine.java tests/CalendarEngineTest.java
java -cp "$out" CalendarEngineTest
