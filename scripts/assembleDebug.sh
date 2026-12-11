#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
source "$repo_root/scripts/buildOutputHelpers.sh"
init_check_log
check_heading Builds

# Remove only each app's local configuration cache; Gradle recreates it.
for dir in "$repo_root"/A[0-9]*_*/; do
   [[ -d $dir ]] || continue
   rm -rf -- "$dir/.gradle/configuration-cache"
done

for dir in "$repo_root"/A[0-9]*_*/; do
   [[ -d $dir ]] || continue
   name=${dir%/}
   name=${name##*/}
   check_start "$name"
   task_log=$(mktemp "${TMPDIR:-/tmp}/debug-build.XXXXXX")
   code=0
   run_logged_gradle "$dir" assembleDebug "$task_log" || code=$?
   if ((code != 0)); then
      check_failure Builds "$name" "$code" "$task_log"
      rm -f -- "$task_log"
      exit "$code"
   fi
   rm -f -- "$task_log"
   check_result OK
done
