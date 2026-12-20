#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
source "$repo_root/scripts/testReportHelpers.sh"
init_check_log
check_heading Android-Tests
plan_tests android

peopledata_project=
for dir in "$repo_root"/A[0-9]*_*/; do
   if [[ -f "${dir}settings.gradle.kts" ]] &&
      grep -Eq '^[[:space:]]*include\([^)]*":PeopleData"' "${dir}settings.gradle.kts"; then
      peopledata_project=$dir
      test_event android PeopleData planned
      break
   fi
done

run_android_tests() {
   local source_dir=$1 project_dir=$2 task=$3
   local name=${source_dir##*/}
   if [[ ! -d "$source_dir/src/androidTest" ]] ||
      [[ -z $(find "$source_dir/src/androidTest" -type f \( -name '*.kt' -o -name '*.java' \) -print -quit) ]]; then
      check_start "$name"
      check_result 'NO-SOURCE (keine Android-Testquellen)'
      test_event android "$name" no-tests
      return
   fi
   run_test_task android "$source_dir" "$project_dir" "$task"
}

shared_tested=false
for dir in "$repo_root"/A[0-9]*_*/; do
   [[ -d $dir ]] || continue
   if [[ $shared_tested == false ]]; then
      run_android_tests "$repo_root/Shared" "$dir" :Shared:connectedDebugAndroidTest
      shared_tested=true
   fi
   if [[ $dir == "$peopledata_project" ]]; then
      run_android_tests "$repo_root/PeopleData" "$dir" :PeopleData:connectedDebugAndroidTest
   fi
   run_android_tests "${dir%/}" "$dir" :connectedDebugAndroidTest
done
