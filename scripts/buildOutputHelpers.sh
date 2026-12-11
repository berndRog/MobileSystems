#!/usr/bin/env bash
# Presentation only. Sourcing this file never starts a check (macOS Bash 3.2).
init_check_log() {
   if [[ -z ${DEBUG_CHECKS_LOG_FILE:-} ]]; then
      mkdir -p -- "$repo_root/logs"
      DEBUG_CHECKS_LOG_FILE=$(mktemp "$repo_root/logs/debug-checks-$(date '+%Y%m%d-%H%M%S')-XXXXXX.log")
      export DEBUG_CHECKS_LOG_FILE
      printf 'Logdatei: %s\n' "$DEBUG_CHECKS_LOG_FILE"
   fi
}

check_heading() {
   printf '\n%s\n%s\n' "$1" '--------------------------------------------------------'
}

check_start() {
   # Keep the current project visible even during a long, otherwise silent call.
   printf '%-36s ' "$1"
}

check_result() {
   printf '%s\n' "$1"
}

run_logged_gradle() {
   local project_dir=$1 task=$2 task_log=$3 code
   local pipeline_codes=()
   # Full stdout/stderr go to both logs, never to the successful console path.
   # The coordinator's tee now sees only progress/results and diagnostics.
   if "$repo_root/gradlew" -p "$project_dir" "$task" --console=plain 2>&1 |
      tee -i -a "$DEBUG_CHECKS_LOG_FILE" > "$task_log"; then
      pipeline_codes=("${PIPESTATUS[@]}")
   else
      pipeline_codes=("${PIPESTATUS[@]}")
   fi
   code=${pipeline_codes[0]}
   if ((code == 0)); then code=${pipeline_codes[1]}; fi
   return "$code"
}

check_failure() {
   local kind=$1 name=$2 code=$3 task_log=$4
   check_result "FEHLER (Exit-Code $code)"
   printf '%s fehlgeschlagen: %s\n' "$kind" "$name" >&2
   # The transcript is already in the full log. Bypass the coordinator tee
   # when replaying it, so each Gradle diagnostic is recorded exactly once.
   if [[ ${DEBUG_CHECKS_CONSOLE_FD:-} == 3 ]]; then
      cat "$task_log" >&3
   else
      cat "$task_log" >&2
   fi
   printf 'Vollständige Logdatei: %s\n' "$DEBUG_CHECKS_LOG_FILE" >&2
}
