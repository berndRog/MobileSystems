#!/usr/bin/env bash
set -euo pipefail

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
repo_root=$(cd -- "$script_dir/.." && pwd -P)

scripts=(assembleDebug.sh testDebugUnitTest.sh connectedDebugAndroidTest.sh)
durations=()
statuses=()

# Check prerequisites before starting any build.
for script in "${scripts[@]}"; do
   if [[ ! -r "$script_dir/$script" ]]; then
      printf 'Skript fehlt oder ist nicht lesbar: %s\n' \
         "$script_dir/$script" >&2
      exit 1
   fi
done

if ! command -v python3 >/dev/null 2>&1; then
   printf 'Python 3 wird zur Auswertung der Tests benötigt.\n' >&2
   exit 1
fi

log_dir="$repo_root/logs"
mkdir -p -- "$log_dir"

log_file="$log_dir/debug-checks-$(date '+%Y%m%d-%H%M%S')-$$.log"
started_at=$(date '+%Y-%m-%d %H:%M:%S %Z')
SECONDS=0

format_duration() {
   local seconds=$1
   printf '%02d:%02d:%02d' \
      "$((seconds / 3600))" \
      "$((seconds / 60 % 60))" \
      "$((seconds % 60))"
}

# Read and aggregate JUnit XML test reports.
summarize_tests() {
   python3 - "$repo_root" \
      "${statuses[1]:-}" \
      "${statuses[2]:-}" <<'PYTHON'
import sys
from pathlib import Path
import xml.etree.ElementTree as ET

repo_root = Path(sys.argv[1])
unit_status = sys.argv[2]
android_status = sys.argv[3]


def count_tests(pattern, status):
    if not status:
        return None

    reports = sorted(repo_root.glob(pattern))

    if not reports:
        return None

    tests = 0
    failures = 0
    errors = 0
    skipped = 0

    for report in reports:
        root = ET.parse(report).getroot()

        for case in root.iter("testcase"):
            tests += 1

            if case.find("failure") is not None:
                failures += 1
            elif case.find("error") is not None:
                errors += 1
            elif case.find("skipped") is not None:
                skipped += 1

    failed = failures + errors
    passed = tests - failed - skipped

    return tests, passed, failed, skipped


def print_result(label, result):
    if result is None:
        print(f"{label:<24} {'Keine Testdaten':>30}")
    else:
        print(
            f"{label:<24}"
            f"{result[0]:>7}"
            f"{result[1]:>7}"
            f"{result[2]:>8}"
            f"{result[3]:>9}"
        )


unit = count_tests(
    "**/build/test-results/testDebugUnitTest/TEST-*.xml",
    unit_status
)

android = count_tests(
    "**/build/outputs/androidTest-results/connected/**/TEST-*.xml",
    android_status
)

print("\nTestprotokoll")
print(
    f"{'':24}"
    f"{'Tests':>7}"
    f"{'OK':>7}"
    f"{'Fehler':>8}"
    f"{'Skipped':>9}"
)
print("-" * 55)

print_result("Unit-Tests", unit)
print_result("Android-Tests", android)

print("-" * 55)

if unit is not None and android is not None:
    total = tuple(a + b for a, b in zip(unit, android))
    print_result("Gesamt", total)
else:
    print("Gesamt: Testdaten unvollständig")

PYTHON
}

summarize() {
   local exit_code=$? total_seconds=$SECONDS i
   trap - EXIT

   {
      printf '\nZeitprotokoll (HH:MM:SS)\n'
      printf 'Start: %s\n' "$started_at"
      printf 'Ende:  %s\n' "$(date '+%Y-%m-%d %H:%M:%S %Z')"

      printf '\n%-32s %-10s %s\n' \
         'Skript' 'Dauer' 'Status'

      printf '%s\n' \
         '--------------------------------------------------------'

      for i in "${!scripts[@]}"; do
         if [[ -n ${durations[$i]:-} ]]; then
            printf '%-32s %s  %s\n' \
               "${scripts[$i]}" \
               "$(format_duration "${durations[$i]}")" \
               "${statuses[$i]}"
         else
            printf '%-32s --:--:--  Nicht ausgeführt\n' \
               "${scripts[$i]}"
         fi
      done

      printf '%-32s %s\n' \
         'Gesamt' "$(format_duration "$total_seconds")"

      # Print the aggregated test results.
      if ! summarize_tests; then
         printf '\nTeststatistik konnte nicht ermittelt werden.\n'
      fi

      printf '\nExit-Code: %s\n' "$exit_code"
      printf 'Logdatei: %s\n' "$log_file"

   } | tee -a "$log_file"

   exit "$exit_code"
}

trap summarize EXIT

for i in "${!scripts[@]}"; do
   printf '\nStarte: %s\n' "${scripts[$i]}" | tee -a "$log_file"

   step_started=$SECONDS
   exit_code=0

   bash "$script_dir/${scripts[$i]}" || exit_code=$?

   durations[$i]=$((SECONDS - step_started))

   if ((exit_code != 0)); then
      statuses[$i]="FEHLER (Exit-Code $exit_code)"
      exit "$exit_code"
   fi

   statuses[$i]='OK'
done