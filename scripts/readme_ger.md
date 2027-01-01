# Shell-Skripte für MobileSystems

[English](readme.md) | Deutsch

Diese Skripte bauen und testen die eigenständigen Android-Apps, erstellen Projekte oder exportieren das Repository. Der Projektstamm ist kein gemeinsamer Gradle-Build aller Apps. Build- und Testskripte verarbeiten Verzeichnisse nach dem Muster `A[0-9]*_*` nacheinander; jede App bindet `Shared` ein. Diese Dokumentation beschreibt die aktuellen Bash- und PowerShell-Implementierungen einschließlich ihrer verbleibenden Unterschiede.

## Voraussetzungen und Aufruf

- **macOS/Linux:** Bash ab 3.2 und übliche Unix-Werkzeuge. Ausführbare Starter direkt oder mit `bash` starten, nicht mit `sh`; die Starter nicht mit `source` einbinden. Hilfsdateien werden intern eingebunden.
- **Windows:** PowerShell **ab 7.0** (`pwsh`), nicht Windows PowerShell 5.1. Die Build-/Test- und Projekterstellungsskripte deklarieren `#requires -Version 7.0`. ZIP-Export benötigt **ab 7.4** und Git im `PATH`.
- Der PowerShell-Koordinator ermittelt `pwsh` über den `PATH` als Anwendung, nicht über den Hostprozess. Damit werden reguläre Installationen und globale .NET-Tool-Launcher unterstützt. Das Installations-/Toolverzeichnis muss im `PATH` liegen (bei globalen Tools typischerweise `$HOME/.dotnet/tools` unter Unix beziehungsweise `%USERPROFILE%\.dotnet\tools` unter Windows). Wird `pwsh` nicht gefunden, bricht er vor dem Anlegen eines Laufs/Logs und vor jeder Prüfphase mit einer erklärenden Meldung und Exit-Code 1 ab.
- Builds und App-Tests benötigen den vollständigen Checkout, den Gradle-Wrapper im Stamm (`gradlew` unter Unix, `gradlew.bat` unter Windows), ein geeignetes JDK (das Projekt verwendet Java 21) und die von Gradle benötigten Android-SDK-Plattformen. Beim ersten Lauf können Downloads von Abhängigkeiten Internetzugriff benötigen.
- `ANDROID_HOME` setzen oder passende app-lokale `local.properties` bereitstellen. SDK-Pfade und Zugangsdaten bleiben rechnerabhängig. Lokale JVM-/Robolectric-Tests benötigen kein verbundenes Gerät, verwenden aber weiterhin die Android-Buildkonfiguration.
- Instrumentierte Android-Tests benötigen einen gestarteten Emulator oder ein autorisiertes USB-/Netzwerkgerät, das über die SDK-Werkzeuge erreichbar ist. Bei Bedarf ein Gerät ausdrücklich auswählen.
- **Python 3** wird für Testskripte/Koordinatoren beider Plattformen und für Skript-Regressionstests benötigt. Bash ruft `python3` auf; PowerShell ermittelt `python3` oder `python` im `PATH` und prüft auf Python 3. `debugTestsReport.py` verwendet nur die Standardbibliothek. Die reinen Buildskripte benötigen kein Python.
- Für den Standalone-Export mit Bash ist `rsync` nötig. Für den Export mit PowerShell genügt `pwsh` ab 7.0. Der Bash-ZIP-Einstieg benötigt `pwsh` ab 7.4 und Git.

Die Beispiele starten im Projektstamm:

~~~bash
export ANDROID_HOME="$HOME/Library/Android/sdk" # macOS-Beispiel; ggf. anpassen
bash ./scripts/assembleDebug.sh
bash ./scripts/testDebugUnitTest.sh
bash ./scripts/connectedDebugAndroidTest.sh
bash ./scripts/runDebugChecks.sh
~~~

~~~powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" # Windows-Beispiel
pwsh -NoProfile -File .\scripts_powershell\assembleDebug.ps1
pwsh -NoProfile -File .\scripts_powershell\testDebugUnitTest.ps1
pwsh -NoProfile -File .\scripts_powershell\connectedDebugAndroidTest.ps1
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
~~~

Die Starter bestimmen den Projektstamm aus ihrem eigenen Speicherort und funktionieren daher auch aus einem anderen Arbeitsverzeichnis. Pfade mit Leerzeichen in Anführungszeichen setzen. `deleteCaches.sh` ist eine unten beschriebene lokale Wartungsausnahme. Weitere PowerShell-Dokumentation steht [hier](../scripts_powershell/readme_ger.md).

## Was die einzelnen Skripte tun

PowerShell-Entsprechungen liegen unter `scripts_powershell/`; Hilfsdateien sind keine eigenständigen Starter.

| Bash-Datei | PowerShell-Entsprechung | Zweck und Ausgaben |
| --- | --- | --- |
| [assembleDebug.sh](assembleDebug.sh) | [assembleDebug.ps1](../scripts_powershell/assembleDebug.ps1) | Entfernt die lokalen Konfigurationscaches der Apps, baut danach alle Debug-Apps und schreibt ein vollständiges Gradle-Log. |
| [testDebugUnitTest.sh](testDebugUnitTest.sh) | [testDebugUnitTest.ps1](../scripts_powershell/testDebugUnitTest.ps1) | Führt lokale JVM-Tests für Shared und PeopleData je einmal und für jede App aus; erzeugt Gradle-Berichte und Logs. |
| [connectedDebugAndroidTest.sh](connectedDebugAndroidTest.sh) | [connectedDebugAndroidTest.ps1](../scripts_powershell/connectedDebugAndroidTest.ps1) | Führt Gerätetests für Shared und PeopleData je einmal und für Apps mit Android-Testquellen aus; die Berichtsauswertung unterscheidet sich je Plattform. |
| [runDebugChecks.sh](runDebugChecks.sh) | [runDebugChecks.ps1](../scripts_powershell/runDebugChecks.ps1) | Koordiniert Build → lokale Tests → Android-Tests mit Zeit- und Testprotokoll. |
| [buildOutputHelpers.sh](buildOutputHelpers.sh) | [buildOutputHelpers.ps1](../scripts_powershell/buildOutputHelpers.ps1) | Definiert kompakte Fortschritts-/Statusausgabe, vollständiges Gradle-Logging und Konsolenausgabe im Fehlerfall. Das Einbinden startet keine Prüfung. |
| [testReportHelpers.sh](testReportHelpers.sh) | [testReportHelpers.ps1](../scripts_powershell/testReportHelpers.ps1) | Steuert Planung, Task-Ausführung, Journalereignisse und Snapshot-Aufbewahrung über den gemeinsamen Python-Berichtsvertrag. |
| [debugTestsReport.py](debugTestsReport.py) | Gemeinsam | Die Python-Befehle `plan`, `event`, `prepare`, `finish` und `summary` bilden den gemeinsamen Berichtsvertrag für Bash und PowerShell; keine Shell dupliziert XML-/Zähllogik. |
| [tests/test_debug_checks.py](tests/test_debug_checks.py) | Prüft auf Unix auch PowerShell, sofern `pwsh` vorhanden ist | Regressionstests mit simuliertem Gradle und temporären Projekten; keine echten App-Builds oder Android-Tests. |
| [create-app-project.sh](create-app-project.sh) | [create-app-project.ps1](../scripts_powershell/create-app-project.ps1) | Erstellt eine Starter-App; Bash und PowerShell wählen aktuell unterschiedliche Zielverzeichnisse. |
| [createStandAlone.sh](createStandAlone.sh) | [createStandAlone.ps1](../scripts_powershell/createStandAlone.ps1) | Kopiert eine vorhandene App mit benötigter Infrastruktur in ein separates Standalone-Projekt. |
| [deleteCaches.sh](deleteCaches.sh) | [deleteCaches.ps1](../scripts_powershell/deleteCaches.ps1) | Lokale Wartung: stoppt Gradle und entfernt rekursiv die Verzeichnisse `build`, `.gradle` und `.kotlin`. |
| [exportZip.sh](exportZip.sh) | [exportZip.ps1](../scripts_powershell/exportZip.ps1) | Exportiert gespeicherte Projektdateien als ZIP; Bash delegiert an den PowerShell-Exporter. |

## Bauen und testen

`assembleDebug` entfernt `.gradle/configuration-cache` aus allen passenden Apps vor dem Bauen. Anschließend wird der Wrapper im Stamm mit `-p <App> assembleDebug` aufgerufen; der globale Gradle-Abhängigkeitscache bleibt erhalten.

`testDebugUnitTest` führt `:Shared:testDebugUnitTest` einmal über die erste App und `:PeopleData:testDebugUnitTest` einmal über die erste App mit PeopleData aus. Jede App erhält ihre eigene `:testDebugUnitTest`-Task. Gradle kann für eine Unit-Task `NO-SOURCE` melden.

`connectedDebugAndroidTest` wählt dieselben App-Builds für `:Shared:connectedDebugAndroidTest` und `:PeopleData:connectedDebugAndroidTest` aus und prüft jede App über ihre eigene Task. Module ohne Kotlin-/Java-Dateien in `src/androidTest` erhalten eine `NO-SOURCE`-Zeile ohne Gradle-Aufruf. Beide Plattformen erhalten bestehende XML-Dateien für die ausdrückliche Cache-Bestätigung und übergeben die rekursive XML-Validierung an dieselbe Python-Auswertung.

Alle Starter stoppen beim ersten fehlgeschlagenen Aufruf. Der Koordinator startet die drei Phasen in getrennten Shell-Prozessen und wiederholt sie nicht automatisch. Alternativ lassen sich die einzelnen Bash-Skripte mit `&&` verketten; dabei entstehen separate Logs und kein gemeinsames Zeit-/Testprotokoll.

~~~bash
ANDROID_SERIAL=emulator-5554 bash ./scripts/connectedDebugAndroidTest.sh
# Auch der Koordinator reicht die Geräteauswahl an seine Kinder weiter:
ANDROID_SERIAL=emulator-5554 bash ./scripts/runDebugChecks.sh
~~~

~~~powershell
$env:ANDROID_SERIAL = 'emulator-5554'
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
~~~

App-Builds und diese Starter nicht gleichzeitig ausführen: Die Apps teilen sich Ausgabeverzeichnisse von Shared und build-logic.

### Konsolenausgabe und vollständige Logs

Jede Phase erhält eine Überschrift. Der Projektname erscheint bereits vor dem Gradle-Aufruf; seine Zeile endet mit `OK`, `NO-SOURCE` oder Fehler/Exit-Code. Task-Zeilen, Cache-Meldungen, wiederholte `BUILD SUCCESSFUL` und Warnungen erscheinen bei Erfolg nicht im Terminal. Die Wrapper verwenden `--console=plain`, ohne `--quiet` oder `--warning-mode=none`: Ausgaben werden umgeleitet, nicht verworfen oder durch eine Änderung des Gradle-Loglevels reduziert.

Beispielhafter Ausschnitt eines erfolgreichen Laufs (die tatsächlichen Skripte verwenden deutsche Beschriftungen für die Zusammenfassung):

~~~text
Starte: testDebugUnitTest.sh

Unit-Tests
--------------------------------------------------------
Shared                               OK
A2_01_Count                          NO-SOURCE
A5_12_NewsApiPagingRetrofit           OK
~~~

Bei einem vollständigen Koordinatorlauf folgen sämtliche Module und die Zeit-/Testübersichten; die obigen Zeilen sind keine protokollierten Testergebnisse. Die vollständige Gradle-Ausgabe einschließlich stdout **und** stderr wird fortlaufend ins Log geschrieben. Bei Fehlern erscheinen zusätzlich Projekt/Prüfungsart, die gesamte Ausgabe des fehlgeschlagenen Aufrufs einschließlich von Gradle ausgegebener Testnamen, dessen Exit-Code und der vollständige Logpfad im Terminal. Bereits protokollierte Gradle-Fehler werden bei der Konsolenausgabe nicht erneut angehängt. Bash verwendet dafür einen separaten Konsolen-Dateideskriptor außerhalb des Koordinator-`tee`; neue Fehler der Berichtsvalidierung werden einmal protokolliert.

| Aufruf | Dauerhaft gespeicherte Dateien relativ zum Projektstamm |
| --- | --- |
| Bash-Koordinator | `logs/debug-checks-<yyyyMMdd-HHmmss>-<Zufall>.log` und ein gleichnamiges Verzeichnis ohne `.log`. |
| Direkter Bash-Starter | Eigenes `logs/debug-checks-<yyyyMMdd-HHmmss>-<Zufall>.log`, sofern kein interner Logpfad geerbt wurde; zeigt den Pfad beim Start an. |
| PowerShell-Koordinator | `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>.log` und ein gleichnamiges Berichtsverzeichnis; vollständige Ausgabe und Zusammenfassungen. |
| Direkter PowerShell-Starter | Eigenes `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>.log`, sofern kein interner Logpfad geerbt wurde. |

Das Laufverzeichnis jedes Koordinators enthält `tests.jsonl` (Modulereignisse), `summary.txt`, `<kind>-<module>-before.json` (Ausgangsbestand), `<kind>-<module>.log` (Test-Task-Ausgabe), `<kind>-<module>-validation.log` sowie validierte XML-Snapshots unter `unit/<module>/` beziehungsweise `android/<module>/`. Build-Ausgaben stehen im Hauptlog; separate Build-Snapshots je App entstehen nicht. `DEBUG_CHECKS_LOG_FILE`, `DEBUG_CHECKS_REPORT_DIR` und der Konsolen-Dateideskriptor dienen der internen Weitergabe; manuelle Einstellungen sind nicht erforderlich.

Direkt gestartete Testskripte beider Plattformen validieren ebenfalls Task-Status und XML. Sie verwenden normalerweise temporäre Berichtsverzeichnisse, statt eine vollständige Sammlung aus Laufjournal und Snapshots aufzubewahren. Ihr vollständiges Gradle-Log bleibt unter `logs/`. Einzelne Starter drucken auf keiner Plattform ein gemeinsames Zeit-/Testprotokoll. Temporäre Task-Ausgaben werden normalerweise nach der Verarbeitung entfernt; Testausgaben des Koordinators bleiben in dessen Laufverzeichnis erhalten.

Gradles ursprüngliche Berichte liegen unter:

- `<App>/build/test-results/testDebugUnitTest/TEST-*.xml` und `<App>/build/reports/tests/testDebugUnitTest/index.html`.
- `<App>/build/outputs/androidTest-results/connected/debug/` und `<App>/build/reports/androidTests/connected/debug/index.html` (gerätespezifische Unterverzeichnisse sind möglich).
- Den entsprechenden Pfaden unter `Shared/build/` und `PeopleData/build/`.

Bei Fehlern zuerst das vollständige Log lesen. Ein gezielter manueller Wiederholungslauf ist ebenfalls möglich, etwa `./gradlew -p A3_05_SwipeDeleteUndo :testDebugUnitTest` unter Unix oder `.\gradlew.bat -p A3_05_SwipeDeleteUndo :testDebugUnitTest` unter Windows.

### Zeitprotokoll, Fehler und Abbruch

Der Koordinator zeigt Start-/Endzeit, Dauer/Status jeder Phase, nicht gestartete Phasen, Gesamtdauer, Exit-Code und Logpfad. Beide zeigen den Pfad des Lauf-Berichtsverzeichnisses. Die Dauer verwendet `HH:MM:SS`. Beide Koordinatoren zeigen lokale und Android-Testzahlen mit `Tests`, `OK`, `Fehler` und `Skipped`; alle Werte werden dynamisch gelesen und nicht fest vorgegeben.

Bash erhält den Exit-Code eines fehlgeschlagenen Kindprozesses beziehungsweise Gradle-Aufrufs auch über `tee`. Ein Loggingfehler liefert einen Fehlercode, wenn der Befehl selbst erfolgreich war. Auf beiden Plattformen liefern Fehler der Berichtsvalidierung 1; eine unvollständige Zusammenfassung macht aus einem sonst erfolgreichen Koordinatorlauf Exit-Code 1. Das Einbinden oder Verschachteln des Koordinators sowie eine auf das Hauptskript verweisende Kinddatei werden mit Code 2 abgelehnt. Hilfsdateien definieren nur Funktionen und starten selbst keine Prüfung.

Der Bash-EXIT-Trap schreibt eine Zusammenfassung bei regulärem Ende, Fehlern und behandeltem Abbruch. Strg+C/SIGINT liefert **130**, SIGTERM **143**. Nur bereits bestätigte Module fließen in eine Teilübersicht ein. SIGKILL oder anderes erzwungenes Beenden des Hosts kann keine Zusammenfassung garantieren.

PowerShell erhält native Gradle-/Kindprozess-Exit-Codes; eine gestoppte Pipeline wird innerhalb von `finally` mit Exit 130 abgeschlossen. Bei Strg+C wird dieselbe partielle Python-Zusammenfassung ausgegeben; geerbte Log-/Berichts-Umgebungsvariablen werden wiederhergestellt. Strg+C wird unter macOS geprüft, nicht nativ unter Windows. Anders als Bash besitzt PowerShell keinen eigenen SIGTERM-Trap oder Rekursionsschutz; erzwungenes Host-Ende kann keine abschließende Übersicht garantieren. Abgeschlossene Snapshots und Journalereignisse bleiben auch ohne Finalisierung nutzbar. Ein Berichtsfehler ersetzt keinen bereits vorhandenen Gradle-/Abbruch-Fehlercode.

### Gemeinsame Teststatistik und Snapshots

Beide Koordinatoren planen Shared, bei Einbindung PeopleData und die ausgewählten App-Verzeichnisse für beide Testarten in `tests.jsonl`. Vor jeder Task werden Signaturen der vorhandenen XML-Dateien aus Metadaten und Inhaltshash erfasst. Nach erfolgreichem Gradle-Exit wird der Status der genau passenden Test-Task im Task-Log verlangt:

| Task- oder Berichtszustand | Gemeinsame Python-Behandlung |
| --- | --- |
| Task ausgeführt | Nur gegenüber dem Ausgangsbestand neue/geänderte XML-Dateien zählen; unveränderte Altdateien werden ausgeschlossen. Mindestens ein neuer Bericht ist erforderlich. |
| `UP-TO-DATE` / `FROM-CACHE` | Ausdrückliche Task-Bestätigung erlaubt die Wiederverwendung vorhandener, unveränderter XML-Dateien. Die Zahlen können wiederverwendete Ergebnisse darstellen, keine jetzt erneut ausgeführten Tests. |
| `NO-SOURCE` / Android-Quellen fehlen | Das Modul trägt null Tests bei; alte XML-Dateien zählen nicht. Module ohne Testquellen werden gesondert aufgeführt. |
| Gradle-Task `SKIPPED` oder fehlende/nicht erfolgreiche Task-Bestätigung | Ergebnisse sind unbestätigt; die Validierung schlägt fehl. Dies unterscheidet sich von einem einzelnen JUnit-Test mit `<skipped>`. |
| Fehlende, unlesbare, beschädigte oder widersprüchliche XML-Dateien | Das Modul ist ungültig, die Diagnose erscheint und der Starter schlägt fehl. Deklarierte Zähler werden, soweit vorhanden, mit den Testfällen abgeglichen. |
| Gradle-Aufruf fehlgeschlagen oder Modul nicht abgeschlossen | Das Modul wird als fehlgeschlagen/laufend markiert; seine alten oder teilweisen Berichte gehen nicht in bestätigte Summen ein. |

Akzeptierte XML-Dateien werden vor dem Zählen ins Laufverzeichnis kopiert. Nachfolgende Builds können diese bestätigten Ergebnisse daher nicht überschreiben. Fälle mit `<failure>`/`<error>` gelten als Fehler, mit `<skipped>` als übersprungen, alle anderen als erfolgreich. Fehlerfälle im XML trotz Gradle-Exit 0 machen das Modul ungültig. Die Zusammenfassung addiert nur bestätigte erfolgreiche Module und Module ohne Tests. Eine unvollständige Übersicht kann daher trotz Modulfehlern `Fehler = 0` anzeigen; sie ist **keine** Zählung sämtlicher Fehler der fehlgeschlagenen/abgebrochenen Phase. Dafür Moduldiagnosen und XML/Logs prüfen. Eine vollständige Gesamtsumme setzt den bestätigten Abschluss beider Testarten und Exit 0 voraus; andernfalls erscheint gegebenenfalls `UNVOLLSTÄNDIG` und die vollständige Gesamtsumme entfällt.

Beide Shells rufen dieselben Befehle von `scripts/debugTestsReport.py` auf: `plan` und `event` verfolgen Modulzustände, `prepare` erfasst den Ausgangsbestand, `finish` bestätigt Task-Status, kopiert und validiert XML, `summary` berechnet die abschließenden Summen. Die bisherige repositoryweite PowerShell-XML-Aggregation entfällt. Nicht erreichte Module, fremde Projekte und unbestätigte Alt-XML können die Summe eines fehlgeschlagenen Laufs nicht mehr erhöhen. PowerShell akzeptiert zusätzlich eine Python-3-Anwendung namens `python`; Bash benötigt `python3`. Laufkennungen und Shell-spezifische Abbruchbehandlung unterscheiden sich, die Statistikregeln nicht.

### Skript-Regressionstests

~~~bash
python3 -B scripts/tests/test_debug_checks.py -v
~~~

Diese auf Unix ausgeführten Tests verwenden simuliertes Gradle für kompakte Ausgabe, vollständige stdout-/stderr-Logs, fehlende Duplikate bei Fehlern, benannte Testfehler, native Exit-Codes, Strg+C, Berichtsvalidierung/Cache-Verhalten, Rekursionsschutz und Bash-Syntax. Mit installiertem `pwsh` prüfen sie auch PowerShell-Ausgabe/Fehlerwiedergabe und parsen die PowerShell-Syntax; andernfalls werden diese Fälle übersprungen. Die PowerShell-Testumgebung kopiert produktive Skripte unverändert und prüft Launcher-Ermittlung, Strg+C und gemeinsame Statistiken gegenüber Bash bei identischen simulierten Ergebnissen, einschließlich Cache-, ungültiger, übersprungener, abgebrochener und nicht erreichter Fälle; nur Gradle wird simuliert. Das belegt keine native Windows-/Android-Ausführung. Der obige Befehl startet weder echtes Gradle noch Gerätetests.

## Eine weitere App erstellen

~~~bash
bash ./scripts/create-app-project.sh A6_01_Sensors
# Aktuelles Bash-Ziel: ../Apps/A6_01_Sensors (neben MobileSystems)
~~~

~~~powershell
pwsh -NoProfile -File .\scripts_powershell\create-app-project.ps1 A6_01_Sensors
# Aktuelles PowerShell-Ziel: .\A6_01_Sensors (innerhalb von MobileSystems)
~~~

Genau einen Namen nach dem Muster `A[1-9][0-9]*_[0-9][0-9]_[A-Za-z][A-Za-z0-9]*` angeben. Die abgeleitete ID für `A6_01_Sensors` lautet `de.rogallab.mobile.a601sensors`. Beide Skripte lehnen vorhandene Ziele ab, prüfen Voraussetzungen, kopieren Gradle-Vorlagen aus `A2_02_Layout`, erstellen Launcher-Manifest und minimale Compose-Activity und verschieben das temporäre Projekt ans Ziel. Bash prüft ID-Kollisionen im benachbarten `Apps`-Verzeichnis; PowerShell prüft App-Verzeichnisse im Repository.

Bash passt Repository-Verweise an und erstellt relative Verknüpfungen vom neuen Projekt zurück nach MobileSystems. PowerShell erstellt Verknüpfungen zur Repository-Infrastruktur am bisherigen Ort mit absoluten Zielen; Windows kann dafür Entwicklermodus oder Rechte für symbolische Links erfordern. Verknüpft werden `gradle/`, `gradle.properties`, beide Wrapper und eine vorhandene `local.properties` im Stamm. Diese Starter-Apps bleiben von MobileSystems abhängig und sind keine Standalone-Exporte. Ein außerhalb des Repositorys mit Bash erzeugtes Projekt wird nicht automatisch von dessen Stapelprüfungen erfasst.

Den ausgegebenen Projektordner in Android Studio öffnen, dort konfigurieren und synchronisieren. Kein Skript baut oder öffnet ihn automatisch. Erzeugte Quell-/Konfigurationsdateien und passende Infrastrukturverknüpfungen versionieren; `local.properties` bleibt lokal. Ungültige Argumente/Namen liefern 2; vorhandene Ziele, fehlende Voraussetzungen und ID-Kollisionen liefern einen Fehlercode.

## Eine App als Standalone-Projekt exportieren

~~~bash
bash ./scripts/createStandAlone.sh A5_01_PeopleRoom3
bash ./scripts/createStandAlone.sh A5_01_PeopleRoom3 --destination "/Pfad außerhalb MobileSystems/PeopleDemo"
bash ./scripts/createStandAlone.sh --help
~~~

~~~powershell
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 A5_01_PeopleRoom3
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 A5_01_PeopleRoom3 -Destination "C:\Exports\PeopleDemo"
pwsh -NoProfile -File ./scripts_powershell/createStandAlone.ps1 --help
~~~

Beide Fassungen kopieren eine vorhandene App, Shared, build-logic, Gradle-Infrastruktur, Wrapper, ProGuard-Konfiguration und Moduldokumentation in ein neues Projekt mit `app/`, `shared/` und bei Einbindung von `PeopleData` mit `peopledata/`. Sie materialisieren Verknüpfungen und passen die kopierten Settings, Builddateien und die Application-ID an. Unerwartete Quellkonfigurationen brechen die exakten Ersetzungen ab. Build-/Cache-/IDE-Ausgaben, lokale SDK-Einstellungen und weitere aufgeführte temporäre Dateien werden ausgeschlossen. Das Ergebnis ist ein Projektordner.

Standardziel ist ein gleichnamiges Geschwisterverzeichnis von MobileSystems. Ein eigenes Ziel bezieht sich relativ auf das Arbeitsverzeichnis des Aufrufers; sein Elternverzeichnis muss außerhalb von MobileSystems existieren. Vorhandene Ziele werden niemals überschrieben. Den kopierten Stamm in Android Studio öffnen und SDK-Pfade/ignorierte Zugangsdaten lokal einrichten. Fehlende Projektargumente liefern 2; normale Validierungs-/Kopierfehler liefern 1.

## Lokale Cache-Wartung

~~~bash
bash ./scripts/deleteCaches.sh
~~~

~~~powershell
pwsh -NoProfile -File ./scripts_powershell/deleteCaches.ps1
~~~

Beide Fassungen ermitteln den Projektstamm aus ihrem Skriptort. Sie stoppen den Gradle-Daemon und entfernen dort die Ordner `build`, `.gradle` und `.kotlin`. Sie überspringen Verzeichnislinks und `App_Data`. Enthält ein Cache `*.db` oder `App_Data`, bleibt er erhalten. Die Cache-Wartung ist ein eigener Aufruf.

## Das Projekt als ZIP exportieren

~~~bash
./scripts/exportZip.sh
./scripts/exportZip.sh "/tmp/MobileSystems Kurs.zip"
./scripts/exportZip.sh --destination "/tmp/MobileSystems Kurs.zip" --force
./scripts/exportZip.sh --help
~~~

Dieser Bash-Einstieg ruft [exportZip.ps1](../scripts_powershell/exportZip.ps1) auf. Er benötigt `pwsh` und implementiert keinen eigenen ZIP-Algorithmus.

- Das Archiv enthält den übergeordneten Ordner `MobileSystems/` mit allen berücksichtigten Apps, Shared, build-logic, Gradle-Konfigurationen und Wrappern.
- Ohne Zielangabe entsteht `MobileSystems-yyyyMMdd-HHmmss-fff.zip` im Projektstamm.
- Relative Ziele beziehen sich auf das Arbeitsverzeichnis des Aufrufers. Das übergeordnete Zielverzeichnis muss existieren.
- Bestehende Archive werden nur mit ausdrücklichem `--force` ersetzt (auch `-Force` möglich). `--destination` akzeptiert auch die Schreibweise `-Destination`.
- Der Exporter verwendet gespeicherte aktuelle Dateien einschließlich neuer, unversionierter Dateien und Git zur Auswertung verschachtelter `.gitignore`-Regeln und Ausnahmen. Globale Git-Ausschlüsse und `.git/info/exclude` gelten ebenfalls.
- Zusätzliche Ausschlüsse entfernen Buildausgaben, Caches, Logs, temporäre Dateien, lokale SDK-Einstellungen, IDE-Metadaten, `.git` und sämtliche ZIP-Dateien. Wrapper-JARs bleiben trotz Regeln wie `*.jar` erhalten.
- Interne symbolische Links werden als normale Dateien bzw. Verzeichnisinhalte archiviert. Externe, defekte oder zyklische Links führen zum Fehler.
- Die Quelle muss ein Git-Arbeitsverzeichnis mit dem Projektverzeichnis als Stamm sein. Der Export ist kein atomarer Snapshot; währenddessen keine Dateien bearbeiten oder Builds starten.

Die vollständigen Ausschlüsse und Einschränkungen stehen in der [ausführlichen Export-Dokumentation mit Prüfbericht](../scripts_powershell/readme_ger.md). Nach dem Entpacken lokale SDK-Einstellungen und ignorierte Zugangsdaten neu einrichten; je nach Entpacker die Ausführungsrechte von `gradlew` wiederherstellen.

Erfolg liefert Code 0. Exportfehler und fehlendes `pwsh` liefern Code 1, ungültige Shell-Argumente Code 2. Der Bash-Einstieg reicht den Exit-Code des PowerShell-Exporters weiter.
