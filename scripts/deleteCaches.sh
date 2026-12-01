#!/usr/bin/env bash
set -euo pipefail
cd /Users/rogallab/1Projects/Android_Projekte/2627/MobileSystems

./gradlew --stop

find . -type d \( \
   -name "build" -o \
   -name ".gradle" -o \
   -name ".kotlin" \
\) -prune -exec rm -rf {} +

