#!/usr/bin/env python3
"""Keep immutable per-module JUnit snapshots for one debug-check run."""

import hashlib
import json
import re
import sys
from pathlib import Path
import xml.etree.ElementTree as ET


def append_event(run_dir, event):
    run_dir.mkdir(parents=True, exist_ok=True)
    with (run_dir / "tests.jsonl").open("a", encoding="utf-8") as journal:
        journal.write(json.dumps(event, ensure_ascii=False) + "\n")


def report_paths(source_dir, kind):
    relative = ("test-results/testDebugUnitTest" if kind == "unit"
                else "outputs/androidTest-results/connected/debug")
    return sorted((source_dir / "build" / relative).rglob("TEST-*.xml"))


def report_data(report):
    data = report.read_bytes()
    stat = report.stat()
    signature = [stat.st_mtime_ns, stat.st_ctime_ns, stat.st_ino,
                 len(data), hashlib.sha256(data).hexdigest()]
    return signature, data


def prepare(source_dir, kind, baseline):
    try:
        inventory = {str(p): report_data(p)[0] for p in report_paths(source_dir, kind)}
        baseline.write_text(json.dumps(inventory), encoding="utf-8")
    except OSError as error:
        print(f"Testberichte vor dem Lauf nicht lesbar: {error}", file=sys.stderr)
        return 1
    return 0


def count_reports(reports):
    counts = [0, 0, 0, 0]  # tests, passed, failed, skipped
    for report in reports:
        root = ET.parse(report).getroot()
        if root.tag not in ("testsuite", "testsuites"):
            raise ValueError(f"Kein JUnit-Bericht: {report.name}")
        cases = list(root.iter("testcase"))
        declared = {
            "tests": len(cases),
            "failures": sum(c.find("failure") is not None for c in cases),
            "errors": sum(c.find("error") is not None for c in cases),
            "skipped": sum(c.find("skipped") is not None for c in cases),
        }
        for attribute, actual in declared.items():
            if attribute in root.attrib and int(root.attrib[attribute]) != actual:
                raise ValueError(f"Widersprüchliche JUnit-Zähler ({attribute}): {report.name}")
        for case in cases:
            counts[0] += 1
            if case.find("failure") is not None or case.find("error") is not None:
                counts[2] += 1
            elif case.find("skipped") is not None:
                counts[3] += 1
            else:
                counts[1] += 1
    return counts


def finish(run_dir, kind, module, source_dir, task, task_log, baseline):
    event = {"kind": kind, "module": module}
    try:
        # A NO-SOURCE/SKIPPED task may leave reports from an earlier invocation.
        log = task_log.read_text(encoding="utf-8", errors="replace")
        match = re.findall(r"^> Task " + re.escape(task) + r"(?: ([A-Z-]+))?\s*$", log, re.M)
        if not match:
            raise ValueError(f"Gradle-Testaufgabe {task} wurde im Aufgabenprotokoll nicht bestätigt")
        outcome = match[-1]
        if outcome not in ("", "UP-TO-DATE", "FROM-CACHE", "NO-SOURCE", "SKIPPED"):
            raise ValueError(f"Nicht erfolgreicher Gradle-Aufgabenstatus: {outcome}")
        if outcome == "NO-SOURCE":
            event.update(state="no-tests", counts=[0, 0, 0, 0])
        elif outcome == "SKIPPED":
            raise ValueError("Gradle hat die Testaufgabe übersprungen; keine bestätigten Ergebnisse")
        else:
            reports = report_paths(source_dir, kind)
            if not reports:
                raise ValueError("Keine XML-Testberichte nach erfolgreichem Gradle-Aufruf")
            before = json.loads(baseline.read_text(encoding="utf-8"))
            current = [(report, *report_data(report)) for report in reports]
            # Timestamp filtering is only appropriate for EXECUTED tasks. Explicit
            # UP-TO-DATE/FROM-CACHE confirmation permits unchanged reports.
            if outcome == "":
                current = [(p, sig, data) for p, sig, data in current
                           if before.get(str(p)) != sig]
                if not current:
                    raise ValueError("Keine neuen XML-Testberichte für die ausgeführte Testaufgabe")
            destination = run_dir / kind / module
            destination.mkdir(parents=True, exist_ok=True)
            snapshots = []
            for index, (report, _, data) in enumerate(current):
                snapshot = destination / f"{index:04d}-{report.name}"
                # Read once: a disappearing/truncated source is reported, not silently counted.
                snapshot.write_bytes(data)
                snapshots.append(snapshot)
            counts = count_reports(snapshots)
            event.update(state="ok", counts=counts, outcome=outcome or "ausgeführt")
            if counts[2]:
                raise ValueError("JUnit meldet Fehler trotz erfolgreichem Gradle-Aufruf")
    except (OSError, ET.ParseError, ValueError) as error:
        event.update(state="invalid", detail=str(error))
        append_event(run_dir, event)
        print(f"Testbericht {module}: {error}", file=sys.stderr)
        return 1
    append_event(run_dir, event)
    return 0


def summarize(run_dir, run_exit_code=0):
    latest = {}
    try:
        for line in (run_dir / "tests.jsonl").read_text(encoding="utf-8").splitlines():
            event = json.loads(line)
            if (event.get("kind") not in ("unit", "android") or
                    not isinstance(event.get("module"), str) or
                    event.get("state") not in ("planned", "running", "failed", "invalid", "no-tests", "ok")):
                raise ValueError("Ungültiger Eintrag im Testjournal")
            if event["state"] == "ok":
                counts = event.get("counts")
                if (not isinstance(counts, list) or len(counts) != 4 or
                        any(type(n) is not int or n < 0 for n in counts) or
                        counts[0] != sum(counts[1:])):
                    raise ValueError("Ungültige Testzahlen im Testjournal")
            latest[event["kind"], event["module"]] = event
    except FileNotFoundError:
        pass
    except (OSError, ValueError) as error:
        print(f"Testjournal unvollständig oder nicht lesbar: {error}")
        return 1

    print("\nTestprotokoll – bestätigte Modulberichte dieses Laufs")
    print("UP-TO-DATE/FROM-CACHE können wiederverwendete Ergebnisse enthalten.")
    print(f"{'':24}{'Tests':>7}{'OK':>7}{'Fehler':>8}{'Skipped':>9}")
    print("-" * 55)
    total = [0, 0, 0, 0]
    complete = run_exit_code == 0
    if run_exit_code:
        print(f"Prüflauf nicht erfolgreich abgeschlossen (Exit-Code {run_exit_code}).")
    for kind, label in (("unit", "Unit-Tests"), ("android", "Android-Tests")):
        events = [event for (k, _), event in latest.items() if k == kind]
        counts = [0, 0, 0, 0]
        incomplete = not events
        for event in events:
            if event["state"] in ("ok", "no-tests"):
                counts = [a + b for a, b in zip(counts, event.get("counts", [0, 0, 0, 0]))]
            else:
                incomplete = True
        suffix = "  UNVOLLSTÄNDIG" if incomplete else ""
        print(f"{label:<24}{counts[0]:>7}{counts[1]:>7}{counts[2]:>8}{counts[3]:>9}{suffix}")
        if not events:
            print("  Nicht ausgeführt; keine Ergebnisse dieses Laufs.")
        for event in events:
            state = event["state"]
            description = {
                "planned": "Nicht ausgeführt",
                "running": "Nicht abgeschlossen / abgebrochen; Berichte nicht gezählt",
                "failed": f"Fehlgeschlagen / abgebrochen (Exit-Code {event.get('code')}); Berichte nicht gezählt",
                "invalid": "Ungültige Ergebnisse: " + event.get("detail", ""),
                "no-tests": "Keine Testquellen (NO-SOURCE)",
            }.get(state)
            if description:
                print(f"  {event['module']}: {description}")
        total = [a + b for a, b in zip(total, counts)]
        complete = complete and not incomplete
    print("-" * 55)
    if complete:
        print(f"{'Gesamt':24}{total[0]:>7}{total[1]:>7}{total[2]:>8}{total[3]:>9}")
    else:
        print("Keine vollständige Gesamtsumme: Testlauf unvollständig.")
    return 0 if complete else 1


def main():
    command, directory, *args = sys.argv[1:]
    run_dir = Path(directory)
    if command == "plan":
        kind, *modules = args
        for module in modules:
            append_event(run_dir, dict(kind=kind, module=module, state="planned"))
    elif command == "event":
        kind, module, state, *code = args
        append_event(run_dir, dict(kind=kind, module=module, state=state,
                                   code=int(code[0]) if code else None))
    elif command == "prepare":
        kind, source, baseline = args
        return prepare(Path(source), kind, Path(baseline))
    elif command == "finish":
        kind, module, source, task, log, baseline = args
        return finish(run_dir, kind, module, Path(source), task, Path(log), Path(baseline))
    elif command == "summary":
        return summarize(run_dir, int(args[0]) if args else 0)
    else:
        raise ValueError(f"Unbekannter Befehl: {command}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
