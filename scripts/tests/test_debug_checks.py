#!/usr/bin/env python3
"""Exercise the runners with a fake Gradle executable; no Android SDK needed."""
import os
import json
import re
from pathlib import Path
import shutil
import signal
import subprocess
import tempfile
import time
import unittest
import xml.etree.ElementTree as ET

SCRIPTS = Path(__file__).resolve().parents[1]
FAKE_GRADLE = r'''#!/usr/bin/env python3
import os
from pathlib import Path
import shutil
import sys
import time
args = sys.argv[1:]
project = Path(args[args.index('-p') + 1])
task = next(a for a in args if a.startswith(':')) if any(a.startswith(':') for a in args) else 'assembleDebug'
source = project.parent / 'Shared' if task.startswith(':Shared:') else project
kind = 'android' if 'connected' in task else 'unit'
mode = os.environ.get('FAKE_MODE', '')
print('GRADLE-STDOUT ' + source.name + ' ' + task, flush=True)
print('GRADLE-STDERR ' + source.name + ' ' + task, file=sys.stderr, flush=True)
# Successful output must stay in the log, independent of the Gradle log level.
print('Configuration cache entry reused.')
for outcome in ('UP-TO-DATE', 'FROM-CACHE', 'NO-SOURCE', 'SKIPPED'):
    print('> Task :unrelated ' + outcome)
print('BUILD SUCCESSFUL')
print('warning: controlled warning', file=sys.stderr, flush=True)
if task == 'assembleDebug':
    if mode == 'build-fail': sys.exit(9)
    sys.exit(0)
if kind == 'android' and source.name == 'A2_02_Test':
    if mode == 'android-fail': sys.exit(7)
    if mode == 'android-abort': sys.exit(130)
    if mode == 'hang':
        print('WAITING-IN-TEST', flush=True)
        while True: time.sleep(0.1)
if kind == 'unit' and mode == 'no-source':
    print('> Task ' + task + ' NO-SOURCE')
    sys.exit(0)
if kind == 'unit' and mode == 'skip':
    print('> Task ' + task + ' SKIPPED')
    sys.exit(0)
if mode in ('cached', 'from-cache', 'cached-all') and (kind == 'unit' or mode == 'cached-all'):
    print('> Task ' + task + (' FROM-CACHE' if mode == 'from-cache' else ' UP-TO-DATE'))
    sys.exit(0)
if kind == 'unit' and mode == 'unit-fail':
    print('SampleTest > failingCase FAILED', flush=True)
    print('ControlledTestException: sample failure', file=sys.stderr, flush=True)
    sys.exit(5)
if kind == 'unit' and mode == 'unconfirmed': sys.exit(0)
if kind == 'unit' and mode == 'failed-task':
    print('> Task ' + task + ' FAILED')
    sys.exit(0)
print('> Task ' + task)
if kind == 'unit' and mode == 'stale': sys.exit(0)
if mode == 'missing' and kind == 'unit':
    shutil.rmtree(source / 'build/test-results/testDebugUnitTest', ignore_errors=True)
    sys.exit(0)
if mode == 'delete-previous' and kind == 'unit' and source.name == 'A2_01_Test':
    shutil.rmtree(project.parent / 'Shared/build/test-results/testDebugUnitTest')
relative = 'outputs/androidTest-results/connected/debug' if kind == 'android' else 'test-results/testDebugUnitTest'
directory = source / 'build' / relative
directory.mkdir(parents=True, exist_ok=True)
xml = '<testsuite tests="1"><testcase name="current"/></testsuite>'
if mode == 'bad-count' and kind == 'unit': xml = '<testsuite tests="2"><testcase/></testsuite>'
if mode == 'malformed' and kind == 'unit': xml = '<testsuite><testcase'
if mode == 'xml-failure' and kind == 'unit': xml = '<testsuite><testcase><failure>failed</failure></testcase></testsuite>'
if mode == 'mixed': xml = '<testsuite tests="2" skipped="1"><testcase name="pass"/><testcase name="skip"><skipped/></testcase></testsuite>'
if mode == 'invalid-root' and kind == 'unit': xml = '<not-junit/>'
if mode == 'nested':
    directory = directory / 'device'
    directory.mkdir(parents=True, exist_ok=True)
(directory / 'TEST-current.xml').write_text(xml)
'''


class DebugChecksTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='debug checks ')
        self.root = Path(self.temp.name)
        shutil.copytree(SCRIPTS, self.root / 'scripts', ignore=shutil.ignore_patterns('tests', '__pycache__'))
        (self.root / 'gradlew').write_text(FAKE_GRADLE)
        (self.root / 'gradlew').chmod(0o755)
        for module in ('Shared', 'A2_01_Test', 'A2_02_Test'):
            for kind in ('test', 'androidTest'):
                directory = self.root / module / 'src' / kind
                directory.mkdir(parents=True)
                (directory / 'Example.kt').touch()
        # Old reports deliberately include a module that is never selected.
        for module in ('Shared', 'A2_01_Test', 'A2_02_Test', 'OldModule'):
            for relative in ('test-results/testDebugUnitTest', 'outputs/androidTest-results/connected/debug'):
                directory = self.root / module / 'build' / relative
                directory.mkdir(parents=True)
                (directory / 'TEST-old.xml').write_text('<testsuite>' + '<testcase name="old"/>' * 9 + '</testsuite>')
        # Fresh unit runs replace their task output, just as Gradle does.
        self.gradle = self.root / 'gradlew'
        self.gradle.write_text(self.gradle.read_text().replace(
            "directory.mkdir(parents=True, exist_ok=True)",
            "directory.mkdir(parents=True, exist_ok=True)\nfor old in directory.glob('TEST-*.xml'): old.unlink()"))

    def tearDown(self):
        self.temp.cleanup()

    def run_checks(self, mode=''):
        return subprocess.run(['/bin/bash', str(self.root / 'scripts/runDebugChecks.sh')],
                              env=dict(os.environ, FAKE_MODE=mode), text=True,
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=20)

    def assert_row(self, text, label, counts):
        line = next(line for line in text.splitlines()
                    if line.startswith(label + ' ') and len(line.split()) >= 5
                    and line.split()[1].isdigit())
        self.assertEqual(list(map(int, line.split()[1:5])), counts)

    def test_success_and_complete_logging(self):
        result = self.run_checks()
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Gesamt', [6, 6, 0, 0])
        log = next((self.root / 'logs').glob('*.log')).read_text()
        self.assertIn('GRADLE-STDERR', log)
        self.assertIn('GRADLE-STDOUT', log)
        self.assertNotIn('OldModule', result.stdout)
        self.assertNotIn('GRADLE-STDOUT', result.stdout)
        self.assertNotIn('GRADLE-STDERR', result.stdout)
        for marker in ('> Task', 'Configuration cache entry reused.', 'BUILD SUCCESSFUL',
                       'warning: controlled warning'):
            self.assertNotIn(marker, result.stdout)
            self.assertIn(marker, log)
        # Two builds plus Shared and both apps in each test phase.
        self.assertEqual(log.count('GRADLE-STDOUT'), 8)
        self.assertEqual(log.count('GRADLE-STDERR'), 8)
        rows = [line for line in result.stdout.splitlines()
                if re.fullmatch(r'(Shared|A2_0[12]_Test)\s+OK', line)]
        self.assertEqual(len(rows), 8, result.stdout)
        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
        self.assertEqual(len(list((self.root / 'logs').glob('*.log'))), 1)
        self.assertEqual([line for line in result.stdout.splitlines() if line.startswith('Starte:')],
                         ['Starte: assembleDebug.sh', 'Starte: testDebugUnitTest.sh',
                          'Starte: connectedDebugAndroidTest.sh'])
        snapshots = list((self.root / 'logs').glob('*/unit/*/*.xml'))
        self.assertEqual(len(snapshots), 3)
        for snapshot in snapshots:
            self.assertEqual([case.get('name') for case in ET.parse(snapshot).getroot().iter('testcase')],
                             ['current'])

    def test_cached_results_are_valid_without_timestamp_filter(self):
        result = self.run_checks('cached')
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Unit-Tests', [27, 27, 0, 0])
        log = next((self.root / 'logs').glob('*.log')).read_text()
        self.assertIn('> Task :testDebugUnitTest UP-TO-DATE', log)
        self.assertNotIn('> Task', result.stdout)

    def test_failure_does_not_count_old_or_unfinished_android_reports(self):
        result = self.run_checks('android-fail')
        self.assertEqual(result.returncode, 7, result.stdout)
        self.assert_row(result.stdout, 'Android-Tests', [2, 2, 0, 0])
        self.assertIn('UNVOLLSTÄNDIG', result.stdout)
        self.assertIn('Keine vollständige Gesamtsumme', result.stdout)

    def test_build_failure_preserves_exit_code_and_has_no_test_results(self):
        result = self.run_checks('build-fail')
        self.assertEqual(result.returncode, 9, result.stdout)
        self.assertIn('Nicht ausgeführt', result.stdout)
        self.assertIn('Keine vollständige Gesamtsumme', result.stdout)

    def test_not_reached_module_is_not_counted(self):
        directory = self.root / 'A2_03_Test/src/androidTest'
        directory.mkdir(parents=True)
        (directory / 'Example.kt').touch()
        result = self.run_checks('android-fail')
        self.assertEqual(result.returncode, 7, result.stdout)
        self.assertIn('A2_03_Test: Nicht ausgeführt', result.stdout)
        self.assert_row(result.stdout, 'Android-Tests', [2, 2, 0, 0])

    def test_snapshots_survive_deleted_shared_reports(self):
        result = self.run_checks('delete-previous')
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Gesamt', [6, 6, 0, 0])

    def test_standalone_runner_also_checks_missing_reports(self):
        result = subprocess.run(['/bin/bash', str(self.root / 'scripts/testDebugUnitTest.sh')],
                                env=dict(os.environ, FAKE_MODE='missing'), text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=15)
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn('Keine XML-Testberichte', result.stdout)

    def test_no_source_does_not_count_leftover_unit_reports(self):
        result = self.run_checks('no-source')
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Unit-Tests', [0, 0, 0, 0])

    def test_missing_android_sources_are_skipped_without_stale_counts(self):
        shutil.rmtree(self.root / 'A2_02_Test/src/androidTest')
        result = self.run_checks()
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Android-Tests', [2, 2, 0, 0])

    def test_invalid_missing_skipped_or_failing_reports_fail_the_run(self):
        for mode in ('malformed', 'missing', 'skip', 'xml-failure', 'bad-count', 'unconfirmed', 'failed-task', 'stale'):
            with self.subTest(mode=mode):
                result = self.run_checks(mode)
                self.assertEqual(result.returncode, 1, result.stdout)
                self.assertIn('UNVOLLSTÄNDIG', result.stdout)
                self.assertNotIn('Traceback', result.stdout)

    def test_ctrl_c_preserves_130_and_marks_partial_results(self):
        output = self.root / 'interrupt.log'
        with output.open('w') as stream:
            process = subprocess.Popen(['/bin/bash', str(self.root / 'scripts/runDebugChecks.sh')],
                                       env=dict(os.environ, FAKE_MODE='hang'), stdout=stream,
                                       stderr=subprocess.STDOUT, start_new_session=True)
            try:
                deadline = time.monotonic() + 15
                # Synchronize with the live full log, not the intentionally quiet console.
                while not any('WAITING-IN-TEST' in log.read_text()
                              for log in (self.root / 'logs').glob('*.log')):
                    if process.poll() is not None or time.monotonic() > deadline:
                        self.fail(output.read_text())
                    time.sleep(0.05)
                os.killpg(process.pid, signal.SIGINT)
                process.wait(timeout=10)
                self.assertEqual(process.returncode, 130, output.read_text())
            finally:
                if process.poll() is None:
                    os.killpg(process.pid, signal.SIGKILL)
                    process.wait()
        text = output.read_text()
        self.assertEqual(text.count('Zeitprotokoll'), 1)
        logs = list((self.root / 'logs').glob('*.log'))
        self.assertEqual(len(logs), 1)
        log = logs[0].read_text()
        self.assertEqual(log.count('WAITING-IN-TEST'), 1)
        self.assertNotIn('WAITING-IN-TEST', text)
        self.assertEqual(log.count('GRADLE-STDOUT'), 8)
        self.assertEqual(log.count('GRADLE-STDERR'), 8)
        self.assertIn('Exit-Code: 130', log)
        self.assertIn('ABGEBROCHEN', text)
        self.assertIn('Keine vollständige Gesamtsumme', text)
        self.assert_row(text, 'Android-Tests', [2, 2, 0, 0])


    def test_from_cache_accepts_unchanged_unit_reports(self):
        result = self.run_checks('from-cache')
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Unit-Tests', [27, 27, 0, 0])

    def test_cached_android_reports_are_not_deleted(self):
        result = self.run_checks('cached-all')
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Gesamt', [54, 54, 0, 0])

    def test_unit_failure_stops_before_android_phase(self):
        result = self.run_checks('unit-fail')
        self.assertEqual(result.returncode, 5, result.stdout)
        self.assertNotIn('Starte: connectedDebugAndroidTest.sh', result.stdout)
        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
        self.assert_row(result.stdout, 'Unit-Tests', [0, 0, 0, 0])

    def test_recursive_main_call_is_rejected_before_another_log_or_summary(self):
        script = self.root / 'scripts/testDebugUnitTest.sh'
        script.write_text('bash "$(dirname "$0")/runDebugChecks.sh"\n')
        result = self.run_checks()
        self.assertEqual(result.returncode, 2, result.stdout)
        self.assertIn('Verschachtelter Debug-Prüflauf verhindert', result.stdout)
        self.assertEqual(result.stdout.count('Starte: assembleDebug.sh'), 1)
        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
        self.assertEqual(len(list((self.root / 'logs').glob('*.log'))), 1)
        self.assertNotIn('Starte: connectedDebugAndroidTest.sh', result.stdout)

    def test_sourcing_main_from_a_child_is_rejected(self):
        script = self.root / 'scripts/testDebugUnitTest.sh'
        script.write_text('source "$(dirname "$0")/runDebugChecks.sh"\n')
        result = self.run_checks()
        self.assertEqual(result.returncode, 2, result.stdout)
        self.assertIn('darf nicht eingebunden werden', result.stdout)
        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
        self.assertEqual(len(list((self.root / 'logs').glob('*.log'))), 1)

    def test_child_symlink_to_main_is_rejected_early(self):
        script = self.root / 'scripts/testDebugUnitTest.sh'
        script.unlink()
        script.symlink_to('runDebugChecks.sh')
        result = self.run_checks()
        self.assertEqual(result.returncode, 2, result.stdout)
        self.assertIn('verweist auf das Hauptskript', result.stdout)
        self.assertNotIn('Starte:', result.stdout)
        self.assertFalse((self.root / 'logs').exists())

    def test_sourcing_helper_only_defines_functions(self):
        code = 'repo_root=$1; source "$repo_root/scripts/testReportHelpers.sh"; declare -F run_test_task'
        result = subprocess.run(['/bin/bash', '-c', code, 'helper-test', str(self.root)],
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=10)
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assertNotIn('Starte:', result.stdout)
        self.assertNotIn('GRADLE-', result.stdout)
        self.assertFalse((self.root / 'logs').exists())

    def test_planning_errors_are_logged_and_stop_all_phases(self):
        helper = self.root / 'scripts/testReportHelpers.sh'
        helper.write_text(helper.read_text() + "\nplan_tests() { echo PLAN-STDERR >&2; return 19; }\n")
        result = self.run_checks()
        self.assertEqual(result.returncode, 19, result.stdout)
        self.assertNotIn('Starte:', result.stdout)
        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
        log = next((self.root / 'logs').glob('*.log')).read_text()
        self.assertEqual(log.count('PLAN-STDERR'), 1)
        self.assertEqual(result.stdout.count('PLAN-STDERR'), 1)
        self.assertNotIn('GRADLE-STDOUT', log)

    def test_unchanged_leftover_files_are_excluded_from_executed_task(self):
        code = self.gradle.read_text().replace("for old in directory.glob('TEST-*.xml'): old.unlink()",
                                             "for old in directory.glob('TEST-current.xml'): old.unlink()")
        self.gradle.write_text(code)
        result = self.run_checks()
        self.assertEqual(result.returncode, 0, result.stdout)
        self.assert_row(result.stdout, 'Gesamt', [6, 6, 0, 0])

    def test_failed_run_has_no_complete_sum_even_if_all_modules_finished(self):
        result = self.run_checks()
        self.assertEqual(result.returncode, 0, result.stdout)
        run_dir = next(p for p in (self.root / 'logs').iterdir() if p.is_dir())
        report = subprocess.run(['python3', str(self.root / 'scripts/debugTestsReport.py'),
                                 'summary', str(run_dir), '130'], text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=10)
        self.assertEqual(report.returncode, 1, report.stdout)
        self.assertIn('Keine vollständige Gesamtsumme', report.stdout)
        self.assertIn('Exit-Code 130', report.stdout)

    def run_standalone(self, script, mode):
        return subprocess.run(['/bin/bash', str(self.root / 'scripts' / script)],
                              env=dict(os.environ, FAKE_MODE=mode), text=True,
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=20)

    def test_failure_transcripts_are_logged_once_directly_and_through_coordinator(self):
        cases = (('assembleDebug.sh', 'build-fail', 9, 'A2_01_Test', 'assembleDebug'),
                 ('testDebugUnitTest.sh', 'unit-fail', 5, 'Shared', ':Shared:testDebugUnitTest'),
                 ('connectedDebugAndroidTest.sh', 'android-fail', 7, 'A2_02_Test', ':connectedDebugAndroidTest'))
        for script, mode, code, name, task in cases:
            for coordinated in (False, True):
                with self.subTest(script=script, coordinated=coordinated):
                    shutil.rmtree(self.root / 'logs', ignore_errors=True)
                    result = self.run_checks(mode) if coordinated else self.run_standalone(script, mode)
                    self.assertEqual(result.returncode, code, result.stdout)
                    logs = list((self.root / 'logs').glob('*.log'))
                    self.assertEqual(len(logs), 1)
                    log = logs[0].read_text()
                    for stream in ('GRADLE-STDOUT', 'GRADLE-STDERR'):
                        marker = f'{stream} {name} {task}'
                        self.assertEqual(log.count(marker), 1, log)
                        self.assertEqual(result.stdout.count(marker), 1, result.stdout)
                    self.assertIn(f'FEHLER (Exit-Code {code})', result.stdout)
                    self.assertIn('Vollständige Logdatei:', result.stdout)
                    self.assertIn(str(logs[0]), result.stdout)
                    if mode == 'unit-fail':
                        for marker in ('SampleTest > failingCase FAILED',
                                       'ControlledTestException: sample failure'):
                            self.assertEqual(log.count(marker), 1, log)
                            self.assertEqual(result.stdout.count(marker), 1, result.stdout)
                        self.assertIn('Unit-Tests fehlgeschlagen: Shared', result.stdout)

    def test_report_diagnostics_are_retained_once_without_replaying_gradle(self):
        for coordinated in (False, True):
            with self.subTest(coordinated=coordinated):
                shutil.rmtree(self.root / 'logs', ignore_errors=True)
                result = self.run_checks('missing') if coordinated else self.run_standalone('testDebugUnitTest.sh', 'missing')
                self.assertEqual(result.returncode, 1, result.stdout)
                log = next((self.root / 'logs').glob('*.log')).read_text()
                diagnostic = 'Testbericht Shared: Keine XML-Testberichte nach erfolgreichem Gradle-Aufruf'
                self.assertEqual(log.count(diagnostic), 1, log)
                self.assertEqual(result.stdout.count(diagnostic), 1, result.stdout)
                self.assertEqual(log.count('GRADLE-STDOUT Shared :Shared:testDebugUnitTest'), 1)
                self.assertNotIn('GRADLE-STDOUT', result.stdout)

    def test_standalone_success_is_compact_and_retains_both_streams(self):
        result = self.run_standalone('testDebugUnitTest.sh', '')
        self.assertEqual(result.returncode, 0, result.stdout)
        log = next((self.root / 'logs').glob('*.log')).read_text()
        for marker in ('GRADLE-STDOUT', 'GRADLE-STDERR'):
            self.assertEqual(log.count(marker), 3)
            self.assertNotIn(marker, result.stdout)
        self.assertNotIn('> Task', result.stdout)
        self.assertNotIn('warning: controlled warning', result.stdout)
        self.assertEqual(len(re.findall(r'^(Shared|A2_0[12]_Test)\s+OK$', result.stdout, re.M)), 3)

    def test_shell_syntax_with_system_bash(self):
        for name in ('runDebugChecks.sh', 'assembleDebug.sh', 'testDebugUnitTest.sh',
                     'connectedDebugAndroidTest.sh', 'testReportHelpers.sh', 'buildOutputHelpers.sh'):
            result = subprocess.run(['/bin/bash', '-n', str(self.root / 'scripts' / name)],
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            self.assertEqual(result.returncode, 0, result.stdout)


@unittest.skipUnless(os.name != 'nt' and shutil.which('pwsh'),
                     'PowerShell output fixtures require pwsh and the Unix fake Gradle wrapper')
class PowerShellOutputTest(unittest.TestCase):
    def setUp(self):
        DebugChecksTest.setUp(self)
        target = self.root / 'scripts_powershell'
        shutil.copytree(SCRIPTS.parent / 'scripts_powershell', target)
        # Exercise the production coordinator unchanged, including shell resolution.
        self.assertEqual((target / 'runDebugChecks.ps1').read_bytes(),
                         (SCRIPTS.parent / 'scripts_powershell/runDebugChecks.ps1').read_bytes())

    def tearDown(self):
        DebugChecksTest.tearDown(self)

    def run_script(self, script, mode='', **environment):
        return subprocess.run(['pwsh', '-NoLogo', '-NoProfile', '-File',
                               str(self.root / 'scripts_powershell' / script)],
                              env=dict(os.environ, FAKE_MODE=mode, **environment), text=True,
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=30)

    def test_success_is_compact_and_retains_complete_logs(self):
        for script, calls in (('testDebugUnitTest.ps1', 3), ('runDebugChecks.ps1', 8)):
            with self.subTest(script=script):
                shutil.rmtree(self.root / 'logs', ignore_errors=True)
                result = self.run_script(script, PYTHONIOENCODING='ascii')
                self.assertEqual(result.returncode, 0, result.stdout)
                log = next((self.root / 'logs').glob('*.log')).read_text()
                for marker in ('GRADLE-STDOUT', 'GRADLE-STDERR'):
                    self.assertEqual(log.count(marker), calls, log)
                    self.assertNotIn(marker, result.stdout)
                for marker in ('> Task', 'Configuration cache entry reused.', 'BUILD SUCCESSFUL',
                               'warning: controlled warning'):
                    self.assertIn(marker, log)
                    self.assertNotIn(marker, result.stdout)
                rows = re.findall(r'^(Shared|A2_0[12]_Test)\s+OK$', result.stdout, re.M)
                self.assertEqual(len(rows), calls, result.stdout)
                if script == 'runDebugChecks.ps1':
                    self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
                    # Only the confirmed modules of this run contribute, as in Bash.
                    DebugChecksTest.assert_row(self, result.stdout, 'Gesamt', [6, 6, 0, 0])

        # Start the installed launcher with its normal environment, then remove
        # PATH inside that live shell. Even a dotnet-tool launcher can start this
        # check, while the production coordinator must report its missing child shell.
        shutil.rmtree(self.root / 'logs', ignore_errors=True)
        result = subprocess.run(
            [shutil.which('pwsh'), '-NoLogo', '-NoProfile', '-Command',
             "$env:PATH = ''; & $env:CHECK_MAIN; exit $LASTEXITCODE"],
            env=dict(os.environ, CHECK_MAIN=str(self.root / 'scripts_powershell/runDebugChecks.ps1')),
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=20)
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn("'pwsh' wurde im PATH nicht gefunden", result.stdout)
        self.assertNotIn('Starte:', result.stdout)
        self.assertFalse((self.root / 'logs').exists())

    def test_failure_transcripts_and_named_test_errors_are_logged_once(self):
        cases = (('assembleDebug.ps1', 'build-fail', 9, 'A2_01_Test', 'assembleDebug'),
                 ('testDebugUnitTest.ps1', 'unit-fail', 5, 'Shared', ':Shared:testDebugUnitTest'),
                 ('connectedDebugAndroidTest.ps1', 'android-fail', 7, 'A2_02_Test', ':connectedDebugAndroidTest'))
        for script, mode, code, name, task in cases:
            for coordinated in (False, True):
                with self.subTest(script=script, coordinated=coordinated):
                    shutil.rmtree(self.root / 'logs', ignore_errors=True)
                    result = self.run_script('runDebugChecks.ps1' if coordinated else script, mode)
                    self.assertEqual(result.returncode, code, result.stdout)
                    log = next((self.root / 'logs').glob('*.log')).read_text()
                    for stream in ('GRADLE-STDOUT', 'GRADLE-STDERR'):
                        marker = f'{stream} {name} {task}'
                        self.assertEqual(log.count(marker), 1, log)
                        self.assertEqual(result.stdout.count(marker), 1, result.stdout)
                    self.assertIn(f'FEHLER (Exit-Code {code})', result.stdout)
                    self.assertIn('Vollständige Logdatei:', result.stdout)
                    if mode == 'unit-fail':
                        for marker in ('SampleTest > failingCase FAILED',
                                       'ControlledTestException: sample failure'):
                            self.assertEqual(log.count(marker), 1, log)
                            self.assertEqual(result.stdout.count(marker), 1, result.stdout)
                        self.assertIn('Unit-Tests fehlgeschlagen: Shared', result.stdout)

    def test_statistics_match_bash_for_identical_gradle_outcomes(self):
        modes = ('', 'cached', 'from-cache', 'cached-all', 'no-source', 'skip',
                 'build-fail', 'unit-fail', 'android-fail', 'android-abort',
                 'malformed', 'missing', 'bad-count', 'xml-failure', 'invalid-root',
                 'unconfirmed', 'failed-task', 'stale', 'delete-previous', 'mixed',
                 'nested', 'no-android-sources', 'not-reached')
        for mode in modes:
            with self.subTest(mode=mode):
                results = []
                for family in ('bash', 'pwsh'):
                    # Fresh identical source/report inventories for each platform.
                    fixture = DebugChecksTest()
                    fixture.setUp()
                    try:
                        shutil.copytree(SCRIPTS.parent / 'scripts_powershell', fixture.root / 'scripts_powershell')
                        fake_mode = mode
                        if mode == 'no-android-sources':
                            shutil.rmtree(fixture.root / 'A2_02_Test/src/androidTest')
                            fake_mode = ''
                        elif mode == 'not-reached':
                            source = fixture.root / 'A2_03_Test/src/androidTest'
                            source.mkdir(parents=True)
                            (source / 'Example.kt').touch()
                            reports = fixture.root / 'A2_03_Test/build/outputs/androidTest-results/connected/debug'
                            reports.mkdir(parents=True)
                            (reports / 'TEST-old.xml').write_text('<testsuite>' + '<testcase/>' * 9 + '</testsuite>')
                            fake_mode = 'android-fail'
                        command = (['/bin/bash', str(fixture.root / 'scripts/runDebugChecks.sh')]
                                   if family == 'bash' else ['pwsh', '-NoLogo', '-NoProfile', '-File',
                                       str(fixture.root / 'scripts_powershell/runDebugChecks.ps1')])
                        result = subprocess.run(command, env=dict(os.environ, FAKE_MODE=fake_mode),
                                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                                text=True, timeout=30)
                        self.assertIn('Testprotokoll – bestätigte Modulberichte dieses Laufs', result.stdout)
                        report_dir = next(p for p in (fixture.root / 'logs').iterdir() if p.is_dir())
                        events = [json.loads(l) for l in (report_dir / 'tests.jsonl').read_text().splitlines()]
                        latest = {}
                        for event in events:
                            latest[event['kind'], event['module']] = {
                                key: event[key] for key in ('state', 'counts', 'code', 'outcome') if key in event
                            }
                        self.assertNotIn(('unit', 'OldModule'), latest)
                        # Compare the Python-generated summary text, not timing/log paths.
                        summary = (report_dir / 'summary.txt').read_text()
                        results.append((result.returncode, latest, summary))
                        if mode in ('android-fail', 'not-reached', 'android-abort'):
                            DebugChecksTest.assert_row(self, result.stdout, 'Android-Tests', [2, 2, 0, 0])
                            self.assertIn('Keine vollständige Gesamtsumme', summary)
                            if mode == 'not-reached':
                                self.assertEqual(latest['android', 'A2_03_Test']['state'], 'planned')
                                self.assertIn('A2_03_Test: Nicht ausgeführt', summary)
                        if mode in ('', 'delete-previous', 'nested'):
                            DebugChecksTest.assert_row(self, result.stdout, 'Gesamt', [6, 6, 0, 0])
                            self.assertEqual(len(list((report_dir / 'unit').glob('*/*.xml'))), 3)
                        if mode == 'mixed':
                            DebugChecksTest.assert_row(self, result.stdout, 'Gesamt', [12, 6, 0, 6])
                        self.assertEqual(result.stdout.count('Zeitprotokoll'), 1)
                    finally:
                        fixture.tearDown()
                self.assertEqual(results[0], results[1], mode)

    def test_ctrl_c_keeps_only_confirmed_powershell_results(self):
        output = self.root / 'interrupt.log'
        with output.open('w') as stream:
            process = subprocess.Popen(['pwsh', '-NoLogo', '-NoProfile', '-File',
                                        str(self.root / 'scripts_powershell/runDebugChecks.ps1')],
                                       env=dict(os.environ, FAKE_MODE='hang'), stdout=stream,
                                       stderr=subprocess.STDOUT, start_new_session=True)
            try:
                deadline = time.monotonic() + 20
                while not any('WAITING-IN-TEST' in log.read_text()
                              for log in (self.root / 'logs').glob('*.log')):
                    if process.poll() is not None or time.monotonic() > deadline:
                        self.fail(output.read_text())
                    time.sleep(0.05)
                os.killpg(process.pid, signal.SIGINT)
                process.wait(timeout=15)
                self.assertEqual(process.returncode, 130, output.read_text())
            finally:
                if process.poll() is None:
                    os.killpg(process.pid, signal.SIGKILL)
                    process.wait()
        text = output.read_text()
        self.assertEqual(text.count('Zeitprotokoll'), 1, text)
        self.assertIn('Keine vollständige Gesamtsumme', text)
        self.assertIn('ABGEBROCHEN', text)
        DebugChecksTest.assert_row(self, text, 'Android-Tests', [2, 2, 0, 0])
        self.assertNotIn('WAITING-IN-TEST', text)

    def test_python_is_required_before_any_phase(self):
        # The host is already running when PATH is limited to the pwsh launcher.
        command = "$env:PATH = Split-Path -Parent (Get-Command pwsh -CommandType Application).Source; & $env:CHECK_MAIN; exit $LASTEXITCODE"
        result = subprocess.run(['pwsh', '-NoLogo', '-NoProfile', '-Command', command],
                                env=dict(os.environ, CHECK_MAIN=str(self.root / 'scripts_powershell/runDebugChecks.ps1')),
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=20)
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertIn('Python 3 wird zur Testauswertung benötigt', result.stdout)
        self.assertNotIn('Starte:', result.stdout)
        self.assertFalse((self.root / 'logs').exists())

    def test_powershell_syntax(self):
        command = r"""
$bad = $false
Get-ChildItem -LiteralPath $env:CHECK_PS_SCRIPTS -Filter '*.ps1' | ForEach-Object {
    $tokens = $null; $errors = $null
    [void][System.Management.Automation.Language.Parser]::ParseFile($_.FullName, [ref]$tokens, [ref]$errors)
    if ($errors.Count) { $bad = $true; $errors | ForEach-Object { Write-Output $_ } }
}
if ($bad) { exit 1 }
"""
        result = subprocess.run(['pwsh', '-NoLogo', '-NoProfile', '-Command', command],
                                env=dict(os.environ, CHECK_PS_SCRIPTS=str(self.root / 'scripts_powershell')),
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=20)
        self.assertEqual(result.returncode, 0, result.stdout)


if __name__ == '__main__':
    unittest.main()
