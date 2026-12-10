#!/usr/bin/env bash
# Sourced by the two test runners. Compatible with macOS Bash 3.2.

reports_tool="$repo_root/scripts/debugTestsReport.py"

plan_tests() {
   local kind=$1 dir name
   local modules=(Shared)
   for dir in "$repo_root"/A[0-9]*_*/; do
      [[ -d $dir ]] || continue
      name=${dir%/}
      modules+=("${name##*/}")
   done
   if [[ -n ${DEBUG_CHECKS_REPORT_DIR:-} ]]; then
      python3 "$reports_tool" plan "$DEBUG_CHECKS_REPORT_DIR" "$kind" "${modules[@]}"
   fi
}

test_event() {
   if [[ -n ${DEBUG_CHECKS_REPORT_DIR:-} ]]; then
      python3 "$reports_tool" event "$DEBUG_CHECKS_REPORT_DIR" "$@"
   fi
}

run_test_task() {
   local kind=$1 source_dir=$2 project_dir=$3 task=$4
   local name=${source_dir##*/} task_log code validation_dir baseline
   local pipeline_codes=()
   printf '%s: %s\n' "$( [[ $kind == unit ]] && printf Unit-Tests || printf Android-Tests )" "$name"
   test_event "$kind" "$name" running

   # Each runner keeps its Gradle transcript, including the task outcome.
   task_log=$(mktemp "${TMPDIR:-/tmp}/debug-test.XXXXXX")
   validation_dir=${DEBUG_CHECKS_REPORT_DIR:-}
   if [[ -z $validation_dir ]]; then
      validation_dir=$(mktemp -d "${TMPDIR:-/tmp}/debug-reports.XXXXXX")
   fi
   baseline="$validation_dir/$kind-$name-before.json"
   # Preserve cache results. For executed tasks, only newly written reports count.
   python3 "$reports_tool" prepare "$validation_dir" "$kind" "$source_dir" "$baseline"
   if "$repo_root/gradlew" -p "$project_dir" "$task" --console=plain --warning-mode=none 2>&1 | tee -i "$task_log"; then
      pipeline_codes=("${PIPESTATUS[@]}")
   else
      pipeline_codes=("${PIPESTATUS[@]}")
   fi
   code=${pipeline_codes[0]}
   if ((code == 0)); then code=${pipeline_codes[1]}; fi
   if ((code != 0)); then
      test_event "$kind" "$name" failed "$code" || true
      if [[ -n ${DEBUG_CHECKS_REPORT_DIR:-} ]]; then
         mv -- "$task_log" "$DEBUG_CHECKS_REPORT_DIR/$kind-$name.log" || true
      else
         rm -f -- "$task_log"
         rm -rf -- "$validation_dir"
      fi
      return "$code"
   fi

   code=0
   python3 "$reports_tool" finish "$validation_dir" \
      "$kind" "$name" "$source_dir" "$task" "$task_log" "$baseline" || code=$?
   if [[ -n ${DEBUG_CHECKS_REPORT_DIR:-} ]]; then
      # Retain task output with its run's snapshots for later diagnosis.
      mv -- "$task_log" "$DEBUG_CHECKS_REPORT_DIR/$kind-$name.log"
   else
      rm -f -- "$task_log"
      rm -rf -- "$validation_dir"
   fi
   if ((code != 0)); then return "$code"; fi
   printf 'OK: %s\n' "$name"
}
