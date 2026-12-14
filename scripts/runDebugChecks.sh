#!/usr/bin/env bash
# Reject sourcing/nesting before installing traps or allocating another run/log.
if [[ ${BASH_SOURCE[0]} != "$0" ]]; then
   printf 'runDebugChecks.sh darf nicht eingebunden werden; separat ausführen.\n' >&2
   return 2
fi
if [[ -n ${DEBUG_CHECKS_ACTIVE_RUN:-} ]]; then
   printf 'Verschachtelter Debug-Prüflauf verhindert (aktiver Hauptlauf: %s).\n' "$DEBUG_CHECKS_ACTIVE_RUN" >&2
   exit 2
fi
set -euo pipefail
export DEBUG_CHECKS_ACTIVE_RUN="$$:$0"

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
repo_root=$(cd -- "$script_dir/.." && pwd -P)
scripts=(assembleDebug.sh testDebugUnitTest.sh connectedDebugAndroidTest.sh)
durations=()
statuses=()
active_step=-1

for script in "${scripts[@]}" testReportHelpers.sh buildOutputHelpers.sh debugTestsReport.py; do
   if [[ "$script_dir/$script" -ef "${BASH_SOURCE[0]}" && $script != debugTestsReport.py ]]; then
      printf 'Ungültiger Aufrufweg: %s verweist auf das Hauptskript.\n' "$script" >&2
      exit 2
   fi
   if [[ ! -r "$script_dir/$script" ]]; then
      printf 'Skript fehlt oder ist nicht lesbar: %s\n' "$script_dir/$script" >&2
      exit 1
   fi
done
if ! command -v python3 >/dev/null 2>&1; then
   printf 'Python 3 wird zur Auswertung der Tests benötigt.\n' >&2
   exit 1
fi

log_dir="$repo_root/logs"
mkdir -p -- "$log_dir"
# A unique directory keeps snapshots separate from earlier runs.
run_dir=$(mktemp -d "$log_dir/debug-checks-$(date '+%Y%m%d-%H%M%S')-XXXXXX")
log_file="$run_dir.log"
export DEBUG_CHECKS_LOG_FILE="$log_file"
export DEBUG_CHECKS_REPORT_DIR="$run_dir"
# Replay already logged Gradle errors directly to the console, outside the tee.
exec 3>&2
export DEBUG_CHECKS_CONSOLE_FD=3
started_at=$(date '+%Y-%m-%d %H:%M:%S %Z')
SECONDS=0

format_duration() {
   local seconds=$1
   printf '%02d:%02d:%02d' "$((seconds / 3600))" "$((seconds / 60 % 60))" "$((seconds % 60))"
}

summarize() {
   local exit_code=$? total_seconds=$SECONDS i summary_code=0
   trap - EXIT INT TERM
   # Reporting must never hide the original build/test/interrupt exit code.
   set +e
   if ((active_step >= 0)); then
      durations[$active_step]=$((SECONDS - step_started))
      statuses[$active_step]="Nicht abgeschlossen (Exit-Code $exit_code)"
      if ((exit_code == 130 || exit_code == 143)); then
         statuses[$active_step]="ABGEBROCHEN (Exit-Code $exit_code)"
      fi
   fi
   python3 "$script_dir/debugTestsReport.py" summary "$run_dir" "$exit_code" > "$run_dir/summary.txt" 2>&1
   summary_code=$?
   if ((exit_code == 0 && summary_code != 0)); then exit_code=1; fi
   {
      printf '\nZeitprotokoll (HH:MM:SS)\nStart: %s\nEnde:  %s\n' \
         "$started_at" "$(date '+%Y-%m-%d %H:%M:%S %Z')"
      printf '\n%-32s %-10s %s\n' Skript Dauer Status
      printf '%s\n' '--------------------------------------------------------'
      for i in "${!scripts[@]}"; do
         if [[ -n ${durations[$i]:-} ]]; then
            printf '%-32s %s  %s\n' "${scripts[$i]}" \
               "$(format_duration "${durations[$i]}")" "${statuses[$i]}"
         else
            printf '%-32s --:--:--  Nicht ausgeführt\n' "${scripts[$i]}"
         fi
      done
      printf '%-32s %s\n' Gesamt "$(format_duration "$total_seconds")"
      cat "$run_dir/summary.txt"
      if ((summary_code != 0)); then
         printf '\nTeststatistik ist unvollständig oder nicht verfügbar.\n'
      fi
      printf '\nExit-Code: %s\nLogdatei: %s\nTestberichte: %s\n' "$exit_code" "$log_file" "$run_dir"
   } | tee -i -a "$log_file"
   local report_code=$?
   if ((exit_code == 0 && report_code != 0)); then exit_code=$report_code; fi
   exit "$exit_code"
}

trap summarize EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

# Initialization output belongs to the same log, including planning failures.
plan_run() {
   source "$script_dir/testReportHelpers.sh" || return
   plan_tests unit || return
   plan_tests android
}
if plan_run 2>&1 | tee -i -a "$log_file"; then
   pipeline_codes=("${PIPESTATUS[@]}")
else
   pipeline_codes=("${PIPESTATUS[@]}")
fi
if ((pipeline_codes[0] != 0)); then exit "${pipeline_codes[0]}"; fi
if ((pipeline_codes[1] != 0)); then exit "${pipeline_codes[1]}"; fi

for i in "${!scripts[@]}"; do
   printf '\nStarte: %s\n' "${scripts[$i]}" | tee -i -a "$log_file"
   active_step=$i
   step_started=$SECONDS
   # Capture stdout AND stderr; read PIPESTATUS immediately in either branch.
   if bash "$script_dir/${scripts[$i]}" 2>&1 | tee -i -a "$log_file"; then
      pipeline_codes=("${PIPESTATUS[@]}")
   else
      pipeline_codes=("${PIPESTATUS[@]}")
   fi
   exit_code=${pipeline_codes[0]}
   if ((exit_code == 0)); then exit_code=${pipeline_codes[1]}; fi
   durations[$i]=$((SECONDS - step_started))
   active_step=-1
   if ((exit_code != 0)); then
      if ((exit_code == 130 || exit_code == 143)); then
         statuses[$i]="ABGEBROCHEN (Exit-Code $exit_code)"
      else
         statuses[$i]="FEHLER (Exit-Code $exit_code)"
      fi
      exit "$exit_code"
   fi
   statuses[$i]=OK
done
