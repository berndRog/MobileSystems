#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
cd -- "$repo_root"

./gradlew --stop

# Datenbanken und App_Data können auch innerhalb eines Cache-Ordners liegen.
find . \( -name 'App_Data' -o -name '*.db' \) -prune -o \
   -type d \( -name 'build' -o -name '.gradle' -o -name '.kotlin' \) \
   -prune -exec bash -c '
      set -e
      for cache do
         protected=$(find "$cache" \( -name "App_Data" -o -name "*.db" \) -print -quit)
         if [[ -n $protected ]]; then
            printf "Cache mit geschützten Daten übersprungen: %s\n" "$cache" >&2
         else
            rm -rf -- "$cache"
         fi
      done
   ' bash {} +
