#!/usr/bin/env bash
# Sourced by the two test runners. Compatible with macOS Bash 3.2.

reports_tool="$repo_root/scripts/debugTestsReport.py"
source "$repo_root/scripts/buildOutputHelpers.sh"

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
   local name=${source_dir##*/} task_log code validation_dir baseline label validation_log
   label=$( [[ $kind == unit ]] && printf Unit-Tests || printf Android-Tests )
   check_start "$name"
   test_event "$kind" "$name" running

   task_log=$(mktemp "${TMPDIR:-/tmp}/debug-test.XXXXXX")
   validation_dir=${DEBUG_CHECKS_REPORT_DIR:-}
   if [[ -z $validation_dir ]]; then
      validation_dir=$(mktemp -d "${TMPDIR:-/tmp}/debug-reports.XXXXXX")
   fi
   baseline="$validation_dir/$kind-$name-before.json"
   validation_log="$validation_dir/$kind-$name-validation.log"
   # Preserve the report contract: baseline, task outcome, validation, snapshots.
   code=0
   python3 "$reports_tool" prepare "$validation_dir" "$kind" "$source_dir" "$baseline" > "$validation_log" 2>&1 || code=$?
   if ((code != 0)); then
      cat "$validation_log" >> "$DEBUG_CHECKS_LOG_FILE"
      check_failure "$label (Berichtsvorbereitung)" "$name" "$code" "$validation_log"
      rm -f -- "$task_log"
      return "$code"
   fi
   run_logged_gradle "$project_dir" "$task" "$task_log" || code=$?
   if ((code != 0)); then
      test_event "$kind" "$name" failed "$code" || true
      check_failure "$label" "$name" "$code" "$task_log"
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
      "$kind" "$name" "$source_dir" "$task" "$task_log" "$baseline" > "$validation_log" 2>&1 || code=$?
   if ((code != 0)); then
      cat "$validation_log" >> "$DEBUG_CHECKS_LOG_FILE"
      check_failure "$label (Testbericht)" "$name" "$code" "$validation_log"
   elif grep -Fq -- "> Task $task NO-SOURCE" "$task_log"; then
      check_result NO-SOURCE
   else
      check_result OK
   fi
   if [[ -n ${DEBUG_CHECKS_REPORT_DIR:-} ]]; then
      mv -- "$task_log" "$DEBUG_CHECKS_REPORT_DIR/$kind-$name.log"
   else
      rm -f -- "$task_log"
      rm -rf -- "$validation_dir"
   fi
   return "$code"
}
