#!/usr/bin/env python3
"""Exercise the runners with a fake Gradle executable; no Android SDK needed."""
import os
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
print('GRADLE-STDERR', file=sys.stderr, flush=True)
if task == 'assembleDebug':
    if mode == 'build-fail': sys.exit(9)
    sys.exit(0)
if kind == 'android' and source.name == 'A2_02_Test':
    if mode == 'android-fail': sys.exit(7)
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
if kind == 'unit' and mode == 'unit-fail': sys.exit(5)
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
        self.assertEqual(log, result.stdout)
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
        self.assertIn('UP-TO-DATE', result.stdout)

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
                while 'WAITING-IN-TEST' not in output.read_text():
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
        self.assertEqual(logs[0].read_text(), text)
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
        self.assertIn('PLAN-STDERR', log)
        self.assertEqual(log, result.stdout)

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

    def test_shell_syntax_with_system_bash(self):
        for name in ('runDebugChecks.sh', 'assembleDebug.sh', 'testDebugUnitTest.sh',
                     'connectedDebugAndroidTest.sh', 'testReportHelpers.sh'):
            result = subprocess.run(['/bin/bash', '-n', str(self.root / 'scripts' / name)],
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            self.assertEqual(result.returncode, 0, result.stdout)


if __name__ == '__main__':
    unittest.main()
