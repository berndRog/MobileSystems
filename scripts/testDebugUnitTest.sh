#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
source "$repo_root/scripts/testReportHelpers.sh"
init_check_log
check_heading Unit-Tests
plan_tests unit

peopledata_project=
for dir in "$repo_root"/A[0-9]*_*/; do
   if [[ -f "${dir}settings.gradle.kts" ]] &&
      grep -Eq '^[[:space:]]*include\([^)]*":PeopleData"' "${dir}settings.gradle.kts"; then
      peopledata_project=$dir
      test_event unit PeopleData planned
      break
   fi
done

shared_tested=false
for dir in "$repo_root"/A[0-9]*_*/; do
   [[ -d $dir ]] || continue
   if [[ $shared_tested == false ]]; then
      run_test_task unit "$repo_root/Shared" "$dir" :Shared:testDebugUnitTest
      shared_tested=true
   fi
   if [[ $dir == "$peopledata_project" ]]; then
      run_test_task unit "$repo_root/PeopleData" "$dir" :PeopleData:testDebugUnitTest
   fi
   run_test_task unit "${dir%/}" "$dir" :testDebugUnitTest
done
