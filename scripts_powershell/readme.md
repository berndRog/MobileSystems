# PowerShell scripts for MobileSystems

English | [Deutsch](readme_ger.md)

These scripts build/test independent Android apps, create a starter app, or export the repository. The root is not an aggregate Gradle build. Build/test runners process matching `A[0-9]*_*` directories in name order; Shared's tests run once through the first app, and PeopleData's tests run once through the first app that includes it. The report lists each library separately. Bash and PowerShell now use the same Python report validation and counting implementation.

## Requirements and invocation

- Standalone export with Bash needs `rsync`. The PowerShell version copies with PowerShell.
- **PowerShell 7.0 or later** (`pwsh`), not Windows PowerShell 5.1. ZIP export requires **7.4 or later** and Git in `PATH`.
- `runDebugChecks.ps1` resolves the application `pwsh` through `PATH`, supporting regular installations and global .NET-tool launchers. Keep the installation/tool directory in `PATH`; a missing launcher produces a clear error before any phase starts.
- **Python 3** for `testDebugUnitTest.ps1`, `connectedDebugAndroidTest.ps1`, and `runDebugChecks.ps1`. The report helper resolves `python3`, then `python`, and verifies version 3. Only the standard library is used; build-only, generator and ZIP scripts do not need Python.
- A complete checkout including the root wrappers, `gradle/`, `build-logic/`, `Shared/`, and `scripts/debugTestsReport.py`.
- Builds/app tests need a suitable JDK (Java 21 in this project), Android SDK/platforms and machine-local SDK configuration through `ANDROID_HOME` or app-local `local.properties`. Initial Gradle downloads may need network access.
- Instrumented Android tests additionally need a running emulator or authorized Android device. Local JVM/Robolectric tests need no connected device.
- App generation on Windows requires Developer Mode or symbolic-link privileges. The local execution policy must permit the reviewed scripts; these scripts do not change it.

Windows runners need no Bash/WSL/Git Bash. They use `gradlew.bat` on Windows and executable `gradlew` on macOS/Linux. See the [Bash and shared reporting reference](../scripts/readme.md).

~~~powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" # Windows example; adjust
pwsh -NoProfile -File .\scripts_powershell\assembleDebug.ps1
pwsh -NoProfile -File .\scripts_powershell\testDebugUnitTest.ps1
pwsh -NoProfile -File .\scripts_powershell\connectedDebugAndroidTest.ps1
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
$LASTEXITCODE
~~~

Scripts resolve paths from `$PSScriptRoot`; another working directory is fine. Quote paths containing spaces. Execute runners, do not dot-source them; the two helper files are dot-sourced internally and start no checks themselves. An explicit `pwsh -NoProfile -File /path/to/script.ps1` also works on macOS/Linux.

## What each script does

| Bash file | PowerShell counterpart | Purpose and outputs |
| --- | --- | --- |
| [assembleDebug.sh](../scripts/assembleDebug.sh) | [assembleDebug.ps1](assembleDebug.ps1) | Clears each app's local configuration cache, then builds every debug app; writes a full Gradle log. |
| [testDebugUnitTest.sh](../scripts/testDebugUnitTest.sh) | [testDebugUnitTest.ps1](testDebugUnitTest.ps1) | Runs JVM tests for Shared and PeopleData once each, and for every app; generates Gradle reports and logs. |
| [connectedDebugAndroidTest.sh](../scripts/connectedDebugAndroidTest.sh) | [connectedDebugAndroidTest.ps1](connectedDebugAndroidTest.ps1) | Runs device tests for Shared and PeopleData once each, and for apps with Android test sources; report handling differs by platform. |
| [runDebugChecks.sh](../scripts/runDebugChecks.sh) | [runDebugChecks.ps1](runDebugChecks.ps1) | Coordinates build → local tests → Android tests, with timing and test summaries. |
| [buildOutputHelpers.sh](../scripts/buildOutputHelpers.sh) | [buildOutputHelpers.ps1](buildOutputHelpers.ps1) | Defines compact progress/status output, full Gradle logging, and console replay on failure. Importing it starts no checks. |
| [testReportHelpers.sh](../scripts/testReportHelpers.sh) | [testReportHelpers.ps1](testReportHelpers.ps1) | Drives planning, task execution, journal events and snapshot retention through the shared Python report protocol. |
| [debugTestsReport.py](../scripts/debugTestsReport.py) | Shared | Python commands `plan`, `event`, `prepare`, `finish`, and `summary` implement the shared report contract for Bash and PowerShell; neither shell duplicates the XML/counting logic. |
| [tests/test_debug_checks.py](../scripts/tests/test_debug_checks.py) | Tests PowerShell too when `pwsh` is available on Unix | Regression tests with fake Gradle and temporary projects; no real app builds or Android tests. |
| [create-app-project.sh](../scripts/create-app-project.sh) | [create-app-project.ps1](create-app-project.ps1) | Creates a starter app; Bash and PowerShell currently choose different target directories. |
| [createStandAlone.sh](../scripts/createStandAlone.sh) | [createStandAlone.ps1](createStandAlone.ps1) | Copies an existing app and its required infrastructure into a separate standalone project. |
| [deleteCaches.sh](../scripts/deleteCaches.sh) | [deleteCaches.ps1](deleteCaches.ps1) | Local maintenance: stops Gradle and removes `build`, `.gradle`, and `.kotlin` directories recursively. |
| [exportZip.sh](../scripts/exportZip.sh) | [exportZip.ps1](exportZip.ps1) | Exports saved project files as ZIP; Bash delegates to the PowerShell exporter. |

## Build and test

Individual runner invocations are independent; the coordinator runs the three phases in separate PowerShell processes. Selection and order are unchanged. Modules without Kotlin/Java files in `src/androidTest` get `NO-SOURCE` without a Gradle invocation. Unit tasks are always invoked and may report `NO-SOURCE` themselves. Unlike the older version, the Android runner does not delete old XML or only check a top-level report file: Python validates reports recursively against a baseline and the exact Gradle task status.

~~~powershell
$env:ANDROID_SERIAL = 'emulator-5554'
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
Remove-Item Env:ANDROID_SERIAL
~~~

Do not run app builds or these runners concurrently: Shared and build-logic have common output directories.

### Compact console and complete logs

The project name is printed before its invocation; the row ends with `OK`, `NO-SOURCE`, or a failure/exit code. Gradle task/cache lines, warnings and repeated success messages stay in the log. The wrapper uses `--console=plain`, without `--quiet` or `--warning-mode=none`. Illustrative excerpt, not recorded test results:

~~~text
Unit-Tests
--------------------------------------------------------
Shared                               OK
A2_01_Count                          NO-SOURCE
A5_12_NewsApiPagingRetrofit           OK
~~~

Full Gradle stdout and stderr are logged continuously. A failed invocation's full transcript, project/phase, exit code and log path also appear in the console, without appending that transcript a second time to the same log. New validation diagnostics are logged once.

The coordinator creates `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>/` and the adjacent `.log`. The directory contains `tests.jsonl`, `summary.txt`, `<kind>-<module>-before.json`, task/validation logs and XML snapshots in `unit/<module>/` or `android/<module>/`. Both log and report-directory paths are printed at the end. Direct runners create a separate full log under `logs/` unless they inherit an internal log path. Direct test runners use temporary report directories, validate each module, and print no combined timing/test summary.

Gradle's original XML/HTML remains under `<app>/build/test-results/testDebugUnitTest/`, `<app>/build/reports/tests/testDebugUnitTest/`, `<app>/build/outputs/androidTest-results/connected/debug/`, and `<app>/build/reports/androidTests/connected/debug/`; equivalent library paths are under `Shared/build/` and `PeopleData/build/`.

### Shared test statistics

The coordinator plans both test phases before the build. The common Python commands `plan`, `event`, `prepare`, `finish`, and `summary` implement the same contract as Bash:

- Before each test task, record the old XML signatures. Executed tasks count only new/changed reports; unchanged leftovers are excluded.
- Explicit `UP-TO-DATE`/`FROM-CACHE` task confirmation permits unchanged XML. These counts may be reused results, not tests re-executed now.
- `NO-SOURCE` contributes zero; old files are excluded. A Gradle task marked `SKIPPED` is unconfirmed and fails validation, distinct from an individual JUnit `<skipped>` test.
- Missing/malformed/inconsistent XML or missing/non-successful task confirmation fails validation. Accepted XML is copied into run-local snapshots before counting; later builds cannot overwrite those results.
- Count successful and skipped test cases from confirmed reports. Gradle failure or XML failure despite Gradle exit 0 invalidates that module; failed, interrupted and unreached modules do not contribute old/partial numbers.
- Only confirmed modules enter the summary. An incomplete run may therefore show `Fehler = 0` despite a module failure; inspect its diagnostics/XML. Incomplete runs never print a complete grand total. Unreached modules are listed, not counted.

The former repository-wide PowerShell XML scan is removed. Details are in the [shared snapshot reference](../scripts/readme.md#shared-test-statistics-and-snapshots).

### Timing log, exit codes and interruption

The coordinator prints start/end times with UTC offset, phase durations/statuses, unstarted phases and total duration (`HH:MM:SS`), test statistics and exit code. Nonzero Gradle/child codes are preserved. Validation/incomplete-report errors cause exit 1 if no earlier error exists. Missing Python 3 or `pwsh` is reported before starting phases.

A stopped pipeline/Ctrl+C finalizes with code 130 inside `finally`, writes one partial Python summary, and restores inherited log/report variables. This is tested on macOS; native Windows cancellation has not been exercised. Forced termination cannot guarantee a final summary; confirmed snapshots/journal entries remain available. Compared with Bash, PowerShell uses GUID run IDs, accepts a Python 3 application named `python` as well as `python3`, and has no explicit SIGTERM trap or recursion guard. The statistical rules are identical.

### Script regression tests

On a Unix host with Bash, Python 3 and optional `pwsh`:

~~~bash
python3 -B scripts/tests/test_debug_checks.py -v
~~~

Temporary fixtures copy production scripts unchanged and simulate only Gradle. They compare Bash/PowerShell counts, states and summary text for identical success/cache/NO-SOURCE/SKIPPED/error/abort/unreached inputs, plus snapshots, compact output, complete logging and no duplicate diagnostics. PowerShell syntax is parsed, and an actual SIGINT cancellation is simulated on macOS. PowerShell cases are skipped if `pwsh` is unavailable. These are not real Gradle, Android or native Windows tests.

## Create another app

~~~powershell
pwsh -NoProfile -File .\scripts_powershell\create-app-project.ps1 A6_01_Sensors
~~~

Supply exactly one positional argument matching `A[1-9][0-9]*_[0-9][0-9]_[A-Za-z][A-Za-z0-9]*`. The directory and derived application ID must be unused. For `A6_01_Sensors`, the ID is `de.rogallab.mobile.a601sensors`.

The generator checks prerequisites and collisions, copies `settings.gradle.kts` and `build.gradle.kts` unchanged from `A2_02_Layout`, and creates a launcher manifest and a small Compose `MainActivity` displaying the app name. Generated text uses UTF-8 without BOM and LF; template files are copied byte-for-byte.

`gradle/`, `gradle.properties`, `gradlew`, and `gradlew.bat` are linked to the repository root; an existing root `local.properties` is linked too. Unlike the Bash generator, this variant uses **absolute symbolic-link targets** for compatibility with PowerShell 7.0. Update these links after moving the checkout. There is no silent fallback to independent file copies.

Generation starts in a temporary sibling directory. Failures and normal cancellation clean it up; an existing target is never overwritten. The app is not built or opened automatically. Open its directory directly in Android Studio and validate it:

~~~powershell
# Windows; use ./gradlew instead on macOS/Linux
.\gradlew.bat -p A6_01_Sensors projects
.\gradlew.bat -p A6_01_Sensors assembleDebug
.\gradlew.bat -p A6_01_Sensors :testDebugUnitTest
~~~

Commit the generated source/configuration files and Gradle links; keep `local.properties` local.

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

<a id="projekt-als-zip-exportieren"></a>

## Export the project as ZIP

[exportZip.ps1](exportZip.ps1) replaces Android Studio's “Export ZIP” for the entire project root, including all apps, `Shared`, `build-logic`, and Gradle wrappers under a parent folder `MobileSystems/`.

Requirements: **PowerShell 7.4 or later**, Git in `PATH`, and a Git working tree rooted at the script's project directory. Export does not require Java, the Android SDK, or an external ZIP tool.

~~~powershell
# Timestamped archive in the project root
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1
# Explicit target; its parent directory must exist
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1 -Destination "C:\Backups\MobileSystems course.zip"
# Explicit permission to replace an existing archive
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1 "C:\Backups\MobileSystems course.zip" -Force
~~~

~~~sh
# macOS, from any working directory
pwsh -NoProfile -File "/path with spaces/MobileSystems/scripts_powershell/exportZip.ps1" \
  -Destination "/tmp/MobileSystems course.zip"
~~~

The executable Bash entry point `scripts/exportZip.sh` calls the same implementation and also requires `pwsh` 7.4 or later and Git:

~~~sh
./scripts/exportZip.sh
./scripts/exportZip.sh "/tmp/MobileSystems course.zip"
./scripts/exportZip.sh --destination "/tmp/MobileSystems course.zip" --force
"/path with spaces/MobileSystems/scripts/exportZip.sh" "./My export.zip"
./scripts/exportZip.sh --help
~~~

The Bash entry point accepts `--force` (also `-Force`) and `--destination` (also `-Destination`). It passes through the exporter's exit code; invalid shell arguments return 2 and missing `pwsh` returns 1.

The project root is resolved from `$PSScriptRoot`. Relative destinations refer to the caller's working directory. Without a destination, the archive is `MobileSystems-yyyyMMdd-HHmmss-fff.zip` in the project root. Existing archives require `-Force`; there is no interactive confirmation. The exporter builds a temporary archive beside the destination and publishes it only after successful completion. Export errors go to stderr with exit code 1; success returns 0.

Selection uses current saved files, including modified and untracked files. Git is only the ignore engine (`git check-ignore --no-index -z --stdin`), not a source of committed or staged contents. Current ignore rules therefore apply to tracked files too. Git handles nested `.gitignore` files and `!` exceptions, including the rule that a file cannot be re-included while its parent directory remains excluded. `.git/info/exclude` and global Git exclusions also apply, so selection may differ between computers.

Additional exclusions override Git exceptions:

- Directories `.git`, `.gradle`, `.kotlin`, `.idea`, `build`, `out`, `log`/`logs`, `tmp`/`temp`, `.cache`/`caches`, `captures`, `.cxx`, and `.externalNativeBuild` at every level.
- `local.properties`, including links, `.DS_Store`, and `Thumbs.db`.
- Files ending in `.zip`, `.apk`, `.aab`, `.class`, `.dex`, `.hprof`, `.log`, `.tmp`, `.temp`, `.swp`, `.swo`, `.bak`, `.iml`, `.ipr`, `.iws`, or `~`. This excludes all previous ZIP exports regardless of their names.
- Existing Git rules additionally exclude items such as signing keys.

Specific exception: `gradle/wrapper/gradle-wrapper.jar` files, including app-local paths, remain included despite Git rules such as `*.jar`. Required shared Gradle files are checked before writing; missing or ignored required files cause an explanatory error.

Internal symbolic links are archived as normal files or directory contents. For directory links, Git checks the link paths and actual source paths with their respective ignore rules, because Git cannot directly check paths below a symbolic link. The extracted copy is independent of link permissions and old absolute targets. External, broken, or cyclic links fail the export.

Unix executable permissions are stored, but restoration depends on the extraction tool; `chmod +x gradlew` may be needed. Empty directories are omitted. An extracted archive has no Git metadata; exporting it again requires initializing its own Git working tree.

Avoid builds and file edits during export: it is not an atomic snapshot. Only saved files are read, not unsaved editor buffers. Reconfigure local SDK paths and ignored credentials after extraction. An archive-content check does not replace a Gradle build.

## Validation

The following records are retained from the existing documentation; this documentation transfer did not rerun builds or functional tests.

After renaming to `exportZip.ps1` and adding `scripts/exportZip.sh`, macOS tests with Bash 3.2 and PowerShell 7.6.9 produced archives with 1,767 entries and identical file contents through both entry points. Extraction and all 17 app directories were checked. Default destinations, foreign working directories, checkout/destination paths with spaces, Unicode destination names, overwrite protection, `--force`, invalid arguments, help, and missing `pwsh` were tested. All 3,554 checks passed, as did `bash -n` and `git diff --check`. No Windows execution was performed.

The original ZIP export was tested on macOS with PowerShell 7.6.9: an archive with 1,766 files was extracted into a temporary path with spaces. All 308 checks passed, covering 17 app structures, manifests, Gradle files, materialized wrappers, byte-identical contents including an already modified source file and the new untracked script, Shared, build-logic, and absence of excluded artifacts. Temporary-fixture checks covered nested ignore rules/exceptions, tracked ignored files, untracked Unicode/space-containing source names, wrapper JARs despite `*.jar`, default names, foreign working directories, overwrite protection, `-Force`, error codes, preservation of an old archive on failure, internal/external/broken/cyclic links, and macOS `/var`/`/private/var` aliases. No Gradle build of the extracted copy or Windows execution was performed.

The five original scripts were syntax-checked on macOS with PowerShell 7.4.6 through .NET, with 54 controlled functional tests in temporary projects with spaces in their paths. Gradle was replaced with a test double; only the coordinator's host lookup was mocked for the .NET-started test host. Checks covered execution order, Shared exactly once, error codes, missing/stale/nested reports, timing logs, generator arguments, application-ID collisions, and cleanup when link rights were unavailable. Generated manifest, activity, and both Gradle files were compared byte-for-byte with the Bash original. UTF-8 without BOM, LF, optional SDK configuration, and shared links were checked.

After adding OS-specific wrapper selection, all five scripts were syntax-checked again with PowerShell 7.6.9. A real macOS `assembleDebug.ps1` run successfully built all 17 apps.

**No Windows execution has been performed.** Windows link permissions, native batch invocations, Ctrl+C, filesystem behavior, and archive extraction still require validation there. macOS/Linux tests do not replace those checks. Before production use on Windows, check:

1. Invocation from a foreign working directory and a checkout with spaces.
2. Build/test order and propagation of Gradle error codes.
3. Stopping at the first failure, timing logs, and Ctrl+C.
4. Generator handling of valid/invalid names, existing targets, ID collisions, and missing link permissions.
5. Opening a generated app in Android Studio and building it with `gradlew.bat`.
