# Shell scripts for MobileSystems

English | [Deutsch](readme_ger.md)

These scripts build and test the independent Android apps, create projects, or export the repository. The repository root is not an aggregate Gradle build. Build and test runners process directories matching `A[0-9]*_*` sequentially; each app includes `Shared`. This document describes the current Bash and PowerShell implementations, including their remaining differences.

## Requirements and invocation

- **macOS/Linux:** Bash 3.2 or later and standard Unix tools. Start executable runners directly or with `bash`, not `sh`; do not source the runners. The helper files are sourced internally.
- **Windows:** PowerShell **7.0 or later** (`pwsh`), not Windows PowerShell 5.1. The build/test and project-creation scripts declare `#requires -Version 7.0`. ZIP export needs **7.4 or later** and Git in `PATH`.
- The PowerShell coordinator resolves `pwsh` through `PATH` as an application, not through the hosting process. This supports regular installations and global .NET-tool launchers. Add the installation/tool directory to `PATH` (typically `$HOME/.dotnet/tools` on Unix or `%USERPROFILE%\.dotnet\tools` on Windows for global tools). If `pwsh` cannot be found, it stops before allocating a run/log or starting any phase, with an explanatory message and exit code 1.
- Builds and app tests need the complete checkout, the root Gradle wrapper (`gradlew` on Unix, `gradlew.bat` on Windows), a suitable JDK (the project uses Java 21), and the Android SDK/platforms required by the Gradle configuration. Initial dependency downloads may require network access.
- Set `ANDROID_HOME` or provide suitable app-local `local.properties`. SDK paths and credentials remain machine-specific. Local JVM/Robolectric tests need no connected device, but still use the Android build configuration.
- Instrumented Android tests need a running emulator or an authorized USB/network device accessible through the SDK tools. Select a device explicitly when necessary.
- **Python 3** is required by both platforms' test runners/coordinators and by script regression tests. Bash calls `python3`; PowerShell resolves `python3` or `python` in `PATH` and verifies that it is Python 3. `debugTestsReport.py` uses only the standard library. The build-only runners need no Python.
- Standalone export with Bash needs `rsync`. Standalone export with PowerShell needs `pwsh` 7.0+. The Bash ZIP entry point needs `pwsh` 7.4+ and Git.

Examples start in the repository root:

~~~bash
export ANDROID_HOME="$HOME/Library/Android/sdk" # macOS example; adjust as needed
bash ./scripts/assembleDebug.sh
bash ./scripts/testDebugUnitTest.sh
bash ./scripts/connectedDebugAndroidTest.sh
bash ./scripts/runDebugChecks.sh
~~~

~~~powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" # Windows example
pwsh -NoProfile -File .\scripts_powershell\assembleDebug.ps1
pwsh -NoProfile -File .\scripts_powershell\testDebugUnitTest.ps1
pwsh -NoProfile -File .\scripts_powershell\connectedDebugAndroidTest.ps1
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
~~~

The runners determine the repository root from their own locations, so the caller may use another working directory. Quote paths containing spaces. Further PowerShell documentation is available [here](../scripts_powershell/readme.md).

## What each script does

PowerShell counterparts are in `scripts_powershell/`; helper files are not standalone runners.

| Bash file | PowerShell counterpart | Purpose and outputs |
| --- | --- | --- |
| [assembleDebug.sh](assembleDebug.sh) | [assembleDebug.ps1](../scripts_powershell/assembleDebug.ps1) | Clears each app's local configuration cache, then builds every debug app; writes a full Gradle log. |
| [testDebugUnitTest.sh](testDebugUnitTest.sh) | [testDebugUnitTest.ps1](../scripts_powershell/testDebugUnitTest.ps1) | Runs JVM tests for Shared and PeopleData once each, and for every app; generates Gradle reports and logs. |
| [connectedDebugAndroidTest.sh](connectedDebugAndroidTest.sh) | [connectedDebugAndroidTest.ps1](../scripts_powershell/connectedDebugAndroidTest.ps1) | Runs device tests for Shared and PeopleData once each, and for apps with Android test sources; report handling differs by platform. |
| [runDebugChecks.sh](runDebugChecks.sh) | [runDebugChecks.ps1](../scripts_powershell/runDebugChecks.ps1) | Coordinates build → local tests → Android tests, with timing and test summaries. |
| [buildOutputHelpers.sh](buildOutputHelpers.sh) | [buildOutputHelpers.ps1](../scripts_powershell/buildOutputHelpers.ps1) | Defines compact progress/status output, full Gradle logging, and console replay on failure. Importing it starts no checks. |
| [testReportHelpers.sh](testReportHelpers.sh) | [testReportHelpers.ps1](../scripts_powershell/testReportHelpers.ps1) | Drives planning, task execution, journal events and snapshot retention through the shared Python report protocol. |
| [debugTestsReport.py](debugTestsReport.py) | Shared | Python commands `plan`, `event`, `prepare`, `finish`, and `summary` implement the shared report contract for Bash and PowerShell; neither shell duplicates the XML/counting logic. |
| [tests/test_debug_checks.py](tests/test_debug_checks.py) | Tests PowerShell too when `pwsh` is available on Unix | Regression tests with fake Gradle and temporary projects; no real app builds or Android tests. |
| [create-app-project.sh](create-app-project.sh) | [create-app-project.ps1](../scripts_powershell/create-app-project.ps1) | Creates a starter app; Bash and PowerShell currently choose different target directories. |
| [createStandAlone.sh](createStandAlone.sh) | [createStandAlone.ps1](../scripts_powershell/createStandAlone.ps1) | Copies an existing app and its required infrastructure into a separate standalone project. |
| [deleteCaches.sh](deleteCaches.sh) | [deleteCaches.ps1](../scripts_powershell/deleteCaches.ps1) | Local maintenance: stops Gradle and removes `build`, `.gradle`, and `.kotlin` directories recursively. |
| [exportZip.sh](exportZip.sh) | [exportZip.ps1](../scripts_powershell/exportZip.ps1) | Exports saved project files as ZIP; Bash delegates to the PowerShell exporter. |

## Build and test

`assembleDebug` removes `.gradle/configuration-cache` from every matching app before building. It calls the root wrapper with `-p <app> assembleDebug`; it does not delete the global Gradle dependency cache.

`testDebugUnitTest` runs `:Shared:testDebugUnitTest` once through the first app and `:PeopleData:testDebugUnitTest` once through the first app that includes PeopleData. Each app has its own `:testDebugUnitTest` task. Gradle may report `NO-SOURCE` for unit tasks.

`connectedDebugAndroidTest` selects the same app builds for `:Shared:connectedDebugAndroidTest` and `:PeopleData:connectedDebugAndroidTest` and runs each app's own task. Modules without Kotlin/Java files in `src/androidTest` get a `NO-SOURCE` row and no Gradle invocation. Both platforms preserve existing XML for explicit cache confirmation and delegate recursive XML validation to the same Python evaluator.

All runners stop at the first failing invocation. The coordinator starts the three phases in separate shell processes and does not retry them. Alternatively, chain the individual Bash scripts with `&&`; this creates separate logs and no combined timing/test summary.

~~~bash
ANDROID_SERIAL=emulator-5554 bash ./scripts/connectedDebugAndroidTest.sh
# The coordinator passes the device selection to its children too:
ANDROID_SERIAL=emulator-5554 bash ./scripts/runDebugChecks.sh
~~~

~~~powershell
$env:ANDROID_SERIAL = 'emulator-5554'
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
~~~

Do not run app builds or these runners concurrently: apps share the output directories of Shared and build-logic.

### Console output and full logs

Each phase has a heading. The project name appears before the Gradle invocation; its row ends with `OK`, `NO-SOURCE`, or a failure/exit code. Task lines, cache chatter, repeated `BUILD SUCCESSFUL`, and warnings stay out of the successful console path. The wrappers use `--console=plain`, without `--quiet` or `--warning-mode=none`: output is redirected, not discarded or reduced by changing Gradle's log level.

Illustrative excerpt from a successful run (the actual scripts use German summary labels):

~~~text
Starte: testDebugUnitTest.sh

Unit-Tests
--------------------------------------------------------
Shared                               OK
A2_01_Count                          NO-SOURCE
A5_12_NewsApiPagingRetrofit           OK
~~~

All modules and the timing/test summaries follow in a full coordinator run; the rows above are not recorded test results. Full Gradle stdout **and** stderr are written continuously to the log. On failure, the console also shows the affected project/phase, the failed invocation's complete transcript (including named test failures when Gradle prints them), its exit code, and the full log path. Already logged Gradle errors are not appended again during console replay. Bash sends replay through a separate console descriptor, outside the coordinator's `tee`; new report-validation errors are logged once.

| Invocation | Persistent files under the repository root |
| --- | --- |
| Bash coordinator | `logs/debug-checks-<yyyyMMdd-HHmmss>-<random>.log` plus a same-named directory without `.log`. |
| Direct Bash runner | Own `logs/debug-checks-<yyyyMMdd-HHmmss>-<random>.log` if no internal log path was inherited; prints the path at startup. |
| PowerShell coordinator | `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>.log` plus a same-named report directory; full output and summaries. |
| Direct PowerShell runner | Own `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>.log` if no internal log path was inherited. |

Each coordinator's run directory contains `tests.jsonl` (per-module events), `summary.txt`, `<kind>-<module>-before.json` (baseline), `<kind>-<module>.log` (test-task transcript), `<kind>-<module>-validation.log`, and validated XML snapshots under `unit/<module>/` or `android/<module>/`. Build transcripts are in the main log; no per-app build snapshots are created. `DEBUG_CHECKS_LOG_FILE`, `DEBUG_CHECKS_REPORT_DIR`, and the console descriptor are internal handoffs; no manual setup is needed.

Direct test runners on both platforms still validate task outcomes and XML, but normally use temporary report directories rather than retaining a complete run journal/snapshot collection. Their full Gradle log remains under `logs/`. Neither platform's individual runner prints a combined time/test protocol. Temporary task transcripts are normally removed after processing; coordinator test transcripts are retained in its run directory.

Gradle's original reports remain at:

- `<app>/build/test-results/testDebugUnitTest/TEST-*.xml` and `<app>/build/reports/tests/testDebugUnitTest/index.html`.
- `<app>/build/outputs/androidTest-results/connected/debug/` and `<app>/build/reports/androidTests/connected/debug/index.html` (device-specific subdirectories may occur).
- The equivalent paths under `Shared/build/` and `PeopleData/build/`.

Read the full log first when diagnosing a failure. A targeted manual rerun is also possible, for example `./gradlew -p A3_05_SwipeDeleteUndo :testDebugUnitTest` on Unix or `.\gradlew.bat -p A3_05_SwipeDeleteUndo :testDebugUnitTest` on Windows.

### Timing, errors, and interruption

The coordinator prints start/end times, each phase's duration/status, unstarted phases, total duration, exit code, and log path. Both print the run's report-directory path. Durations use `HH:MM:SS`. Both coordinators display local/Android test totals with `Tests`, `OK`, `Fehler`, and `Skipped`; all values are read dynamically, not hard-coded.

Bash preserves a failed child/Gradle exit code even through `tee`; a logging failure supplies a nonzero code if the command itself succeeded. On both platforms report-validation failures return 1, and an incomplete summary turns an otherwise successful coordinator into exit 1. Sourcing/nesting the coordinator, or a child aliasing the main script, is rejected with code 2. Helpers only define functions; they never start a run themselves.

Bash's EXIT trap writes one summary on normal completion, failure, and handled interruption. Ctrl+C/SIGINT returns **130**; SIGTERM returns **143**. Only already confirmed modules contribute to a partial summary. SIGKILL and other forced host termination cannot produce a guaranteed summary.

PowerShell preserves native Gradle/child exit codes; a stopped pipeline is finalized with exit 130 inside `finally`. Its Ctrl+C path writes the same partial Python summary, and restores inherited log/report environment variables. Ctrl+C is tested on macOS, not natively on Windows. Unlike Bash it has no explicit SIGTERM trap or recursion guard; forced host termination cannot guarantee a final summary. Completed snapshots and journal entries remain usable even when finalization cannot run. A reporting error never replaces an existing nonzero Gradle/interrupt code.

### Shared test statistics and snapshots

Both coordinators plan Shared, PeopleData if included, and the selected app directories for both test kinds in `tests.jsonl`. Before each task it records signatures of existing XML (metadata and content hash). After a successful Gradle exit it requires the exact test task's outcome in the task log:

| Outcome or report state | Shared Python handling |
| --- | --- |
| Executed task | Only new/changed XML relative to the baseline counts; unchanged leftovers are excluded. At least one new report is required. |
| `UP-TO-DATE` / `FROM-CACHE` | Explicit confirmation permits reuse of existing, unchanged XML. Counts can represent reused results, not tests re-executed now. |
| `NO-SOURCE` / Android sources absent | Module contributes zero tests; old XML is not counted. It is listed separately as having no test sources. |
| Gradle task `SKIPPED` or missing/non-successful task confirmation | Results are unconfirmed; validation fails. This differs from an individual JUnit `<skipped>` test. |
| Missing, unreadable, malformed, or inconsistent XML | Module is invalid, diagnostics are printed, and the runner fails. Declared counters, when present, are checked against test cases. |
| Failed Gradle invocation or unfinished module | Module is marked failed/running; its old or partial reports do not enter confirmed totals. |

Accepted XML is copied into the run directory before counting, so subsequent builds cannot overwrite those confirmed results. Cases with `<failure>`/`<error>` are classified as failures, `<skipped>` as skipped, and all others as passed. Failure cases in XML despite Gradle exit 0 invalidate that module. The summary adds only confirmed successful modules and zero-test modules. Therefore an incomplete summary can show `Fehler = 0` despite a failed module; it is **not** a count of every failure from the interrupted/failed phase. Consult the module diagnostics and XML/logs. A complete grand total requires confirmed completion of both test kinds and exit 0; otherwise it says `UNVOLLSTÄNDIG` where applicable and omits the complete grand total.

Both shells call the same `scripts/debugTestsReport.py` commands: `plan` and `event` track module status, `prepare` captures the baseline, `finish` confirms outcomes/copies/validates XML, and `summary` computes the final totals. PowerShell's former repository-wide XML aggregation has been removed. Unreached modules, unrelated projects and unconfirmed old XML cannot inflate a failed run's total. PowerShell additionally accepts a Python 3 application named `python`; Bash requires `python3`. Run IDs and shell-specific cancellation handling differ, not the statistical rules.

### Script regression tests

~~~bash
python3 -B scripts/tests/test_debug_checks.py -v
~~~

These are Unix-hosted stub tests for compact output, complete stdout/stderr logs, no duplicate failure transcripts, named test failures, native exit codes, Ctrl+C, report validation/cache handling, recursion guards, and Bash syntax. With `pwsh` installed they also check PowerShell output/failure replay and parse PowerShell syntax; those cases are skipped otherwise. The PowerShell fixture copies production scripts unchanged and checks launcher lookup, Ctrl+C, and shared statistics against Bash for identical simulated results, including cached, invalid, skipped, aborted and unreached cases; only Gradle is simulated. This does not claim native Windows/Android execution. The command above does not run real Gradle or device tests.

## Create another app

~~~bash
bash ./scripts/create-app-project.sh A6_01_Sensors
# Current Bash target: ../Apps/A6_01_Sensors (next to MobileSystems)
~~~

~~~powershell
pwsh -NoProfile -File .\scripts_powershell\create-app-project.ps1 A6_01_Sensors
# Current PowerShell target: .\A6_01_Sensors (inside MobileSystems)
~~~

Supply exactly one name matching `A[1-9][0-9]*_[0-9][0-9]_[A-Za-z][A-Za-z0-9]*`. The derived ID for `A6_01_Sensors` is `de.rogallab.mobile.a601sensors`. Both scripts reject existing targets, check prerequisites, copy Gradle templates from `A2_02_Layout`, create a launcher manifest/minimal Compose activity, and move a temporary project into place. Bash checks ID collisions in the sibling `Apps` directory; PowerShell checks app directories in the repository.

Bash adjusts repository references and creates relative links from the new project back to MobileSystems. PowerShell creates links to the repository infrastructure at its original location, using absolute targets; Windows may require Developer Mode or symbolic-link privileges. The shared links cover `gradle/`, `gradle.properties`, both wrappers, and an existing root `local.properties`. These starter apps remain dependent on MobileSystems; they are not standalone exports. A Bash-created project outside the repository is not automatically included in the repository's batch runners.

Open the printed project directory in Android Studio and configure/synchronize it there. Neither script automatically builds or opens it. Version the generated source/configuration and appropriate infrastructure links; keep `local.properties` local. Invalid arguments/names return 2; existing targets, missing prerequisites, and ID collisions return nonzero.

## Export one app as a standalone project

~~~bash
bash ./scripts/createStandAlone.sh A5_01_PeopleRoom3
bash ./scripts/createStandAlone.sh A5_01_PeopleRoom3 --destination "/path outside MobileSystems/PeopleDemo"
bash ./scripts/createStandAlone.sh --help
~~~

~~~powershell
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 A5_01_PeopleRoom3
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 A5_01_PeopleRoom3 -Destination "C:\Exports\PeopleDemo"
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 --help
~~~

Both versions copy an existing app, Shared, build-logic, Gradle infrastructure, wrapper, ProGuard configuration, and module documentation into a new project with `app/`, `shared/`, and `peopledata/` if the app includes `PeopleData`. They materialize links and adjust the copied settings, build files, and application ID. Unexpected source configuration aborts the exact replacements. They exclude build output, caches, IDE metadata, local SDK settings, and other listed transient files. The result is a project directory.

The default destination is a same-named sibling of MobileSystems. A custom destination is relative to the caller's working directory; its parent must exist outside MobileSystems. Existing destinations are never overwritten. Open the copied root in Android Studio and set up SDK paths/ignored credentials locally. Missing project arguments return 2; normal validation/copy errors return 1.

## Local cache maintenance

~~~bash
bash ./scripts/deleteCaches.sh
~~~

~~~powershell
pwsh -NoProfile -File ./scripts_powershell/deleteCaches.ps1
~~~

Both versions find the project root from their own locations. They stop the Gradle daemon and remove `build`, `.gradle`, and `.kotlin` directories under that root. They skip directory links and `App_Data`. A cache containing `*.db` or `App_Data` stays in place. Run cache maintenance separately.

## Export the project as ZIP

~~~bash
./scripts/exportZip.sh
./scripts/exportZip.sh "/tmp/MobileSystems course.zip"
./scripts/exportZip.sh --destination "/tmp/MobileSystems course.zip" --force
./scripts/exportZip.sh --help
~~~

This Bash entry point calls [exportZip.ps1](../scripts_powershell/exportZip.ps1). It requires `pwsh` and does not implement a separate ZIP algorithm.

- The archive contains a parent folder `MobileSystems/` with all included apps, Shared, build-logic, Gradle configuration, and wrappers.
- Without a target, the ZIP is created in the project root as `MobileSystems-yyyyMMdd-HHmmss-fff.zip`.
- A relative target is resolved against the caller's working directory. The parent directory must already exist.
- Existing archives are only replaced with explicit `--force` (also accepted as `-Force`). `--destination` also accepts the spelling `-Destination`.
- The exporter uses current saved files, including untracked files, and Git's ignore engine for nested `.gitignore` rules and exceptions. Global Git excludes and `.git/info/exclude` also apply.
- Additional exclusions remove build outputs, caches, logs, temporary files, local SDK settings, IDE metadata, `.git`, and all ZIP files. Wrapper JARs are retained despite rules such as `*.jar`.
- Internal symbolic links are materialized. External, broken, or cyclic links cause an error.
- The source must be a Git working tree rooted at the project directory. The export is not an atomic snapshot; avoid editing files or running builds while it runs.

See the [detailed export documentation and validation](../scripts_powershell/readme.md) for the full exclusions and limitations. After extraction, configure the local SDK and ignored credentials again; depending on the extraction tool, restore executable permission on `gradlew`.

Success returns 0. Export failures and missing `pwsh` return 1; invalid shell arguments return 2. The Bash entry point passes through the PowerShell exporter's exit code.
