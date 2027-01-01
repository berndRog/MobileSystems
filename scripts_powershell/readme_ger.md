# PowerShell-Skripte für MobileSystems

[English](readme.md) | Deutsch

Diese Skripte bauen/testen eigenständige Android-Apps, erstellen eine Starter-App oder exportieren das Repository. Der Stamm ist kein gemeinsamer Gradle-Build. Build-/Testskripte verarbeiten passende `A[0-9]*_*`-Verzeichnisse in Namensreihenfolge; Shared-Tests laufen einmal über die erste App und PeopleData-Tests einmal über die erste App mit PeopleData. Der Bericht führt beide Libraries einzeln auf. Bash und PowerShell verwenden jetzt dieselbe Python-Implementierung für Berichtsvalidierung und Zählung.

## Voraussetzungen und Aufruf

- **PowerShell ab 7.0** (`pwsh`), nicht Windows PowerShell 5.1. ZIP-Export benötigt **ab 7.4** und Git im `PATH`.
- `runDebugChecks.ps1` ermittelt die Anwendung `pwsh` über den `PATH` und unterstützt reguläre Installationen sowie globale .NET-Tool-Launcher. Das Installations-/Toolverzeichnis muss im `PATH` liegen; fehlt der Launcher, erscheint vor jeder Phase eine verständliche Fehlermeldung.
- **Python 3** für `testDebugUnitTest.ps1`, `connectedDebugAndroidTest.ps1` und `runDebugChecks.ps1`. Der Berichtshelfer ermittelt zuerst `python3`, dann `python` und prüft auf Version 3. Es wird nur die Standardbibliothek verwendet; reine Build-, Generator- und ZIP-Skripte benötigen kein Python.
- Vollständiger Checkout einschließlich Wrappern im Stamm, `gradle/`, `build-logic/`, `Shared/` und `scripts/debugTestsReport.py`.
- Builds/App-Tests benötigen ein geeignetes JDK (hier Java 21), Android-SDK/Plattformen und lokale SDK-Konfiguration über `ANDROID_HOME` oder app-lokale `local.properties`. Erste Gradle-Downloads können Internetzugriff benötigen.
- Instrumentierte Android-Tests benötigen zusätzlich einen gestarteten Emulator oder ein autorisiertes Android-Gerät. Lokale JVM-/Robolectric-Tests benötigen kein verbundenes Gerät.
- App-Erstellung unter Windows benötigt Entwicklermodus oder Rechte für symbolische Links. Die lokale Execution Policy muss die geprüften Skripte zulassen; diese verändern sie nicht.

Windows-Starter benötigen weder Bash/WSL/Git Bash noch Unix-Werkzeuge. Sie verwenden unter Windows `gradlew.bat`, unter macOS/Linux das ausführbare `gradlew`. Siehe die [Bash- und gemeinsame Berichtsdokumentation](../scripts/readme_ger.md).

~~~powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" # Windows-Beispiel; anpassen
pwsh -NoProfile -File .\scripts_powershell\assembleDebug.ps1
pwsh -NoProfile -File .\scripts_powershell\testDebugUnitTest.ps1
pwsh -NoProfile -File .\scripts_powershell\connectedDebugAndroidTest.ps1
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
$LASTEXITCODE
~~~

Die Skripte bestimmen Pfade über `$PSScriptRoot`; andere Arbeitsverzeichnisse sind möglich. Pfade mit Leerzeichen in Anführungszeichen setzen. Starter ausführen, nicht dot-sourcen; die beiden Helfer werden intern eingebunden und starten selbst keine Prüfung. Ein ausdrücklicher Aufruf `pwsh -NoProfile -File /Pfad/zum/Skript.ps1` funktioniert auch unter macOS/Linux.

## Was die einzelnen Skripte tun

| Bash-Datei | PowerShell-Entsprechung | Zweck und Ausgaben |
| --- | --- | --- |
| [assembleDebug.sh](../scripts/assembleDebug.sh) | [assembleDebug.ps1](assembleDebug.ps1) | Entfernt die lokalen Konfigurationscaches der Apps, baut danach alle Debug-Apps und schreibt ein vollständiges Gradle-Log. |
| [testDebugUnitTest.sh](../scripts/testDebugUnitTest.sh) | [testDebugUnitTest.ps1](testDebugUnitTest.ps1) | Führt lokale JVM-Tests für Shared und PeopleData je einmal und für jede App aus; erzeugt Gradle-Berichte und Logs. |
| [connectedDebugAndroidTest.sh](../scripts/connectedDebugAndroidTest.sh) | [connectedDebugAndroidTest.ps1](connectedDebugAndroidTest.ps1) | Führt Gerätetests für Shared und PeopleData je einmal und für Apps mit Android-Testquellen aus; die Berichtsauswertung unterscheidet sich je Plattform. |
| [runDebugChecks.sh](../scripts/runDebugChecks.sh) | [runDebugChecks.ps1](runDebugChecks.ps1) | Koordiniert Build → lokale Tests → Android-Tests mit Zeit- und Testprotokoll. |
| [buildOutputHelpers.sh](../scripts/buildOutputHelpers.sh) | [buildOutputHelpers.ps1](buildOutputHelpers.ps1) | Definiert kompakte Fortschritts-/Statusausgabe, vollständiges Gradle-Logging und Konsolenausgabe im Fehlerfall. Das Einbinden startet keine Prüfung. |
| [testReportHelpers.sh](../scripts/testReportHelpers.sh) | [testReportHelpers.ps1](testReportHelpers.ps1) | Steuert Planung, Task-Ausführung, Journalereignisse und Snapshot-Aufbewahrung über den gemeinsamen Python-Berichtsvertrag. |
| [debugTestsReport.py](../scripts/debugTestsReport.py) | Gemeinsam | Die Python-Befehle `plan`, `event`, `prepare`, `finish` und `summary` bilden den gemeinsamen Berichtsvertrag für Bash und PowerShell; keine Shell dupliziert XML-/Zähllogik. |
| [tests/test_debug_checks.py](../scripts/tests/test_debug_checks.py) | Prüft auf Unix auch PowerShell, sofern `pwsh` vorhanden ist | Regressionstests mit simuliertem Gradle und temporären Projekten; keine echten App-Builds oder Android-Tests. |
| [create-app-project.sh](../scripts/create-app-project.sh) | [create-app-project.ps1](create-app-project.ps1) | Erstellt eine Starter-App; Bash und PowerShell wählen aktuell unterschiedliche Zielverzeichnisse. |
| [createStandAlone.sh](../scripts/createStandAlone.sh) | [createStandAlone.ps1](createStandAlone.ps1) | Kopiert eine vorhandene App mit benötigter Infrastruktur in ein separates Standalone-Projekt. |
| [deleteCaches.sh](../scripts/deleteCaches.sh) | [deleteCaches.ps1](deleteCaches.ps1) | Lokale Wartung: stoppt Gradle und entfernt rekursiv die Verzeichnisse `build`, `.gradle` und `.kotlin`. |
| [exportZip.sh](../scripts/exportZip.sh) | [exportZip.ps1](exportZip.ps1) | Exportiert gespeicherte Projektdateien als ZIP; Bash delegiert an den PowerShell-Exporter. |

## Bauen und testen

Einzelskript-Aufrufe sind unabhängig; der Koordinator führt die drei Phasen in getrennten PowerShell-Prozessen aus. Auswahl und Reihenfolge bleiben unverändert. Module ohne Kotlin-/Java-Dateien in `src/androidTest` erhalten `NO-SOURCE` ohne Gradle-Aufruf. Unit-Tasks werden immer aufgerufen und können selbst `NO-SOURCE` melden. Anders als früher löscht der Android-Starter keine Alt-XML und prüft nicht nur auf eine oberste Berichtsdatei: Python validiert Berichte rekursiv gegen Ausgangsbestand und genauen Gradle-Task-Status.

~~~powershell
$env:ANDROID_SERIAL = 'emulator-5554'
pwsh -NoProfile -File .\scripts_powershell\runDebugChecks.ps1
Remove-Item Env:ANDROID_SERIAL
~~~

App-Builds und diese Starter nicht gleichzeitig ausführen: Shared und build-logic besitzen gemeinsame Ausgabeverzeichnisse.

### Kompakte Konsole und vollständige Logs

Der Projektname erscheint vor seinem Aufruf; die Zeile endet mit `OK`, `NO-SOURCE` oder Fehler/Exit-Code. Gradle-Task-/Cache-Zeilen, Warnungen und wiederholte Erfolgsmeldungen bleiben im Log. Der Wrapper verwendet `--console=plain`, ohne `--quiet` oder `--warning-mode=none`. Beispielhafter Ausschnitt, keine protokollierten Testergebnisse:

~~~text
Unit-Tests
--------------------------------------------------------
Shared                               OK
A2_01_Count                          NO-SOURCE
A5_12_NewsApiPagingRetrofit           OK
~~~

Gradles vollständiges stdout und stderr werden fortlaufend protokolliert. Die gesamte Ausgabe eines fehlgeschlagenen Aufrufs, Projekt/Prüfungsart, Exit-Code und Logpfad erscheinen zusätzlich in der Konsole, ohne dieselbe Ausgabe ein zweites Mal ans Log anzuhängen. Neue Validierungsdiagnosen werden einmal protokolliert.

Der Koordinator erstellt `logs/debug-checks-<yyyyMMdd-HHmmss>-<GUID>/` und daneben die `.log`-Datei. Das Verzeichnis enthält `tests.jsonl`, `summary.txt`, `<kind>-<module>-before.json`, Task-/Validierungslogs und XML-Snapshots unter `unit/<module>/` beziehungsweise `android/<module>/`. Log- und Berichtsverzeichnispfad erscheinen zum Schluss. Direkte Starter erzeugen ein eigenes vollständiges Log unter `logs/`, sofern kein interner Logpfad geerbt wurde. Direkte Teststarter verwenden temporäre Berichtsverzeichnisse, validieren jedes Modul und drucken kein gemeinsames Zeit-/Testprotokoll.

Gradles ursprüngliche XML-/HTML-Berichte bleiben unter `<App>/build/test-results/testDebugUnitTest/`, `<App>/build/reports/tests/testDebugUnitTest/`, `<App>/build/outputs/androidTest-results/connected/debug/` und `<App>/build/reports/androidTests/connected/debug/`; entsprechende Library-Pfade liegen unter `Shared/build/` und `PeopleData/build/`.

### Gemeinsame Teststatistik

Der Koordinator plant beide Testphasen vor dem Build. Die gemeinsamen Python-Befehle `plan`, `event`, `prepare`, `finish` und `summary` bilden denselben Vertrag wie unter Bash:

- Vor jeder Test-Task Alt-XML-Signaturen erfassen. Ausgeführte Tasks zählen nur neue/geänderte Berichte; unveränderte Altdateien werden ausgeschlossen.
- Eine ausdrückliche `UP-TO-DATE`-/`FROM-CACHE`-Bestätigung erlaubt unverändertes XML. Die Zahlen können wiederverwendete Ergebnisse statt jetzt erneut ausgeführter Tests darstellen.
- `NO-SOURCE` trägt null bei; Altdateien werden ausgeschlossen. Eine Gradle-Task mit `SKIPPED` ist unbestätigt und scheitert an der Validierung, anders als ein einzelner JUnit-Test mit `<skipped>`.
- Fehlende/beschädigte/widersprüchliche XML-Dateien oder fehlende/nicht erfolgreiche Task-Bestätigung lassen die Validierung scheitern. Akzeptiertes XML wird vor dem Zählen in lauflokale Snapshots kopiert; spätere Builds können diese nicht überschreiben.
- Erfolgreiche und übersprungene Testfälle aus bestätigten Berichten zählen. Gradle-Fehler oder XML-Fehler trotz Gradle-Exit 0 machen das Modul ungültig; fehlgeschlagene, abgebrochene und nicht erreichte Module tragen keine Alt-/Teilzahlen bei.
- Nur bestätigte Module gehen in die Übersicht ein. Ein unvollständiger Lauf kann daher trotz Modulfehlern `Fehler = 0` anzeigen; dessen Diagnose/XML prüfen. Unvollständige Läufe zeigen nie eine vollständige Gesamtsumme. Nicht erreichte Module werden aufgeführt, nicht gezählt.

Die bisherige repositoryweite PowerShell-XML-Suche entfällt. Details stehen in der [gemeinsamen Snapshot-Dokumentation](../scripts/readme_ger.md#gemeinsame-teststatistik-und-snapshots).

### Zeitprotokoll, Exit-Codes und Abbruch

Der Koordinator zeigt Start-/Endzeit mit UTC-Offset, Phasendauern/-status, nicht gestartete Phasen, Gesamtdauer (`HH:MM:SS`), Teststatistik und Exit-Code. Gradle-/Kindprozess-Fehlercodes bleiben erhalten. Validierungs-/unvollständige Berichte führen zu Exit 1, wenn kein früherer Fehler vorliegt. Fehlendes Python 3 oder `pwsh` wird vor dem Start der Phasen gemeldet.

Eine gestoppte Pipeline/Strg+C wird innerhalb von `finally` mit Code 130 abgeschlossen, schreibt eine partielle Python-Zusammenfassung und stellt geerbte Log-/Berichtsvariablen wieder her. Dies wird unter macOS geprüft; natives Windows-Abbruchverhalten wurde nicht ausgeführt. Erzwungenes Beenden garantiert keine abschließende Übersicht; bestätigte Snapshots/Journalereignisse bleiben verfügbar. Gegenüber Bash verwendet PowerShell GUID-Laufkennungen, akzeptiert neben `python3` auch eine Python-3-Anwendung namens `python` und besitzt keinen eigenen SIGTERM-Trap oder Rekursionsschutz. Die Statistikregeln sind identisch.

### Skript-Regressionstests

Auf einem Unix-Host mit Bash, Python 3 und optional `pwsh`:

~~~bash
python3 -B scripts/tests/test_debug_checks.py -v
~~~

Temporäre Testprojekte kopieren produktive Skripte unverändert und simulieren nur Gradle. Sie vergleichen Bash-/PowerShell-Zahlen, Zustände und Zusammenfassung bei identischen Erfolg-/Cache-/NO-SOURCE-/SKIPPED-/Fehler-/Abbruch-/Nichterreicht-Eingaben, außerdem Snapshots, kompakte Ausgabe, vollständiges Logging und fehlende Diagnoseduplikate. PowerShell-Syntax wird geparst; ein echter SIGINT-Abbruch wird unter macOS simuliert. PowerShell-Fälle werden ohne `pwsh` übersprungen. Dies sind keine echten Gradle-, Android- oder nativen Windows-Tests.

## Eine weitere App erstellen

~~~powershell
pwsh -NoProfile -File .\scripts_powershell\create-app-project.ps1 A6_01_Sensors
~~~

Genau ein positionales Argument nach dem Muster `A[1-9][0-9]*_[0-9][0-9]_[A-Za-z][A-Za-z0-9]*` angeben. Das Verzeichnis und die abgeleitete Application-ID müssen frei sein. Für `A6_01_Sensors` lautet die ID `de.rogallab.mobile.a601sensors`.

Der Generator prüft Voraussetzungen und Kollisionen, kopiert `settings.gradle.kts` und `build.gradle.kts` unverändert aus `A2_02_Layout` und erstellt ein Launcher-Manifest sowie eine kleine Compose-`MainActivity` mit dem App-Namen. Neue Textdateien werden als UTF-8 ohne BOM mit LF geschrieben; die Vorlagen bleiben bytegetreu.

`gradle/`, `gradle.properties`, `gradlew` und `gradlew.bat` werden symbolisch mit dem Projektstamm verknüpft; eine vorhandene `local.properties` ebenfalls. Anders als der Bash-Generator verwendet diese Variante aus Kompatibilität mit PowerShell 7.0 **absolute Linkziele**. Nach einem Umzug des Checkouts müssen diese Links angepasst werden. Es gibt keinen stillen Fallback auf separate Dateikopien.

Die Erstellung erfolgt zunächst in einem temporären Geschwisterordner. Fehler und regulärer Abbruch räumen ihn auf; ein vorhandenes Ziel wird nicht überschrieben. Die App wird nicht automatisch gebaut oder geöffnet. Das neue App-Verzeichnis direkt in Android Studio öffnen und prüfen:

~~~powershell
# Windows; unter macOS/Linux stattdessen ./gradlew verwenden
.\gradlew.bat -p A6_01_Sensors projects
.\gradlew.bat -p A6_01_Sensors assembleDebug
.\gradlew.bat -p A6_01_Sensors :testDebugUnitTest
~~~

Quell-/Konfigurationsdateien und Gradle-Links versionieren; `local.properties` bleibt lokal.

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

## Projekt als ZIP exportieren

Als Ersatz für Android Studios „Export ZIP“ exportiert `exportZip.ps1` den gesamten Projektstamm mit allen Apps, `Shared`, `build-logic` und Gradle-Wrappern unter dem Archivordner `MobileSystems/`.

Voraussetzungen: **PowerShell 7.4 oder neuer**, Git im `PATH` und ein Git-Arbeitsverzeichnis, dessen Stamm dem Skript-Projektstamm entspricht. Java, Android SDK und externe ZIP-Werkzeuge werden für den Export nicht benötigt.

~~~powershell
# Windows: Zeitstempelname im Projektstamm
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1

# Eigener ZIP-Dateipfad; das übergeordnete Verzeichnis muss existieren
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1 -Destination "C:\Backups\MobileSystems Kurs.zip"

# Ein vorhandenes Archiv ausdrücklich zum Überschreiben freigeben
pwsh -NoProfile -File .\scripts_powershell\exportZip.ps1 "C:\Backups\MobileSystems Kurs.zip" -Force
~~~

~~~sh
# macOS, auch aus einem beliebigen Arbeitsverzeichnis
pwsh -NoProfile -File "/Pfad mit Leerzeichen/MobileSystems/scripts_powershell/exportZip.ps1" \
  -Destination "/tmp/MobileSystems Kurs.zip"
~~~

Für macOS/Linux gibt es außerdem den ausführbaren Bash-Einstieg `scripts/exportZip.sh`. Er ruft dieselbe PowerShell-Implementierung auf und benötigt ebenfalls `pwsh` ab Version 7.4 sowie Git. Die Exportlogik wird nur einmal gepflegt.

~~~sh
./scripts/exportZip.sh
./scripts/exportZip.sh "/tmp/MobileSystems Kurs.zip"
./scripts/exportZip.sh --destination "/tmp/MobileSystems Kurs.zip" --force
# Auch aus einem fremden Arbeitsverzeichnis:
"/Pfad mit Leerzeichen/MobileSystems/scripts/exportZip.sh" "./Mein Export.zip"
./scripts/exportZip.sh --help
~~~

Der Shell-Einstieg unterstützt `--force` (auch `-Force`) und `--destination` (auch `-Destination`). Er reicht den Exit-Code des Exporters weiter; ungültige Shell-Argumente führen zu Code 2, fehlendes `pwsh` zu Code 1.

Der Stamm wird aus `$PSScriptRoot` ermittelt. Relative Zielpfade beziehen sich auf das aktuelle Arbeitsverzeichnis des Aufrufers. Ohne Zielargument entsteht `MobileSystems-yyyyMMdd-HHmmss-fff.zip` im Projektstamm. Bestehende Archive bleiben ohne `-Force` unverändert; es gibt keine interaktive Rückfrage. Das Archiv wird zunächst als temporäre Datei im Zielverzeichnis erstellt und erst nach erfolgreichem Abschluss verschoben. Fehler werden auf stderr mit Exit-Code 1 gemeldet, Erfolg mit 0.

Die Auswahl basiert auf dem aktuellen Dateisystem, einschließlich geänderter und neuer, noch nicht versionierter Dateien. Git dient ausschließlich als Ignore-Engine (`git check-ignore --no-index -z --stdin`), nicht als Quelle eines Commits oder des Index. Dadurch gelten auch für bereits versionierte Dateien die aktuellen Ausschlüsse. Verschachtelte `.gitignore`-Dateien und `!`-Ausnahmen verarbeitet Git selbst, einschließlich seiner Regel, dass Dateien unter weiterhin ausgeschlossenen Elternverzeichnissen nicht wieder eingeschlossen werden können. Auch `.git/info/exclude` und globale Git-Ausschlüsse gelten; dadurch kann sich die Auswahl zwischen Rechnern unterscheiden.

Zusätzliche feste Ausschlüsse haben Vorrang vor Git-Ausnahmen:

- Verzeichnisse `.git`, `.gradle`, `.kotlin`, `.idea`, `build`, `out`, `log`/`logs`, `tmp`/`temp`, `.cache`/`caches`, `captures`, `.cxx` und `.externalNativeBuild`, auf jeder Ebene.
- `local.properties` (auch als Link), `.DS_Store` und `Thumbs.db`.
- Dateien mit Endungen `.zip`, `.apk`, `.aab`, `.class`, `.dex`, `.hprof`, `.log`, `.tmp`, `.temp`, `.swp`, `.swo`, `.bak`, `.iml`, `.ipr`, `.iws` und Namen mit abschließendem `~`. Damit werden auch alle bisherigen ZIP-Exporte ausgeschlossen, selbst wenn sie anders heißen.
- Die vorhandenen Git-Regeln schließen zusätzlich beispielsweise Signierschlüssel aus.

Gezielte Ausnahme: Dateien am Pfad `gradle/wrapper/gradle-wrapper.jar` (auch unter Apps) bleiben trotz Git-Regeln wie `*.jar` enthalten. Wichtige gemeinsame Gradle-Dateien werden vor dem Schreiben auf Vorhandensein in der Auswahl geprüft; fehlen sie oder werden sie ignoriert, bricht der Export verständlich ab.

Interne symbolische Links werden als normale Dateien bzw. Verzeichnisinhalte archiviert. Bei Verzeichnislinks prüft Git die Linkpfade und die tatsächlichen Quellpfade mit deren jeweiligen Ignore-Regeln, da Git Pfade unterhalb eines symbolischen Links nicht direkt prüfen kann. Das macht die entpackte Kopie unabhängig von Linkrechten und alten absoluten Linkzielen. Externe, defekte oder zyklische Links führen zum Fehler. Unix-Ausführungsrechte werden im ZIP hinterlegt; ob ein Entpacker sie wiederherstellt, hängt vom Werkzeug ab (gegebenenfalls `chmod +x gradlew`). Leere Verzeichnisse werden nicht gespeichert. Die entpackte Kopie hat keine Git-Metadaten; ein weiterer Export benötigt dort zuerst ein eigenes Git-Arbeitsverzeichnis.

Während des Exports sollten keine Builds oder Dateiänderungen laufen: Der Export ist kein atomarer Snapshot. Es werden gespeicherte Dateien gelesen, keine ungespeicherten Editorpuffer. Lokale SDK-Pfade und ignorierte Zugangsdaten müssen nach dem Entpacken neu eingerichtet werden. Ein ZIP-Inhaltstest ersetzt keinen Gradle-Build.

## Validierung

Die folgenden Prüfberichte wurden aus der bisherigen Dokumentation übernommen. Bei dieser Dokumentationsübertragung wurden keine Builds oder Funktionstests erneut ausgeführt.

Nach der Umbenennung in `exportZip.ps1` und Ergänzung von `scripts/exportZip.sh` auf macOS mit Bash 3.2 und PowerShell 7.6.9 erneut geprüft: Beide Aufrufe erzeugten Archive mit 1.767 Einträgen und bytegleichen Dateiinhalten. Die Archive wurden entpackt und die 17 App-Verzeichnisse geprüft. Zusätzlich wurden Standardziel, fremdes Arbeitsverzeichnis, Checkout- und Zielpfade mit Leerzeichen, Unicode im Zielnamen, Überschreibschutz, `--force`, fehlerhafte Argumente, Hilfe und fehlendes `pwsh` geprüft. Insgesamt 3.554 Prüfungen erfolgreich; `bash -n` und `git diff --check` ebenfalls ohne Fehler. Weiterhin keine Windows-Ausführung durchgeführt.

ZIP-Export: Auf macOS mit PowerShell 7.6.9 erfolgreich ausgeführt. Das echte Archiv enthielt 1.766 Dateien und wurde in ein temporäres Verzeichnis mit Leerzeichen entpackt. 308 Prüfungen bestätigten unter anderem alle 17 App-Strukturen mit Manifesten, Gradle-Dateien und materialisierten Wrappern, bytegleiche Inhalte einschließlich einer bereits lokal geänderten Quelldatei und des neuen unversionierten Skripts, Shared und build-logic sowie fehlende Buildartefakte, Caches, Logs, ZIPs und lokale SDK-Konfigurationen. In der entpackten Testkopie wurden zusätzlich verschachtelte Ignore-Regeln und Ausnahmen, bereits versionierte ignorierte Dateien, neue Unicode-/Leerzeichen-Dateinamen, Wrapper-JARs trotz `*.jar`, Standardname, fremdes Arbeitsverzeichnis, Überschreibschutz, `-Force`, Fehlercodes, Erhalt eines alten Archivs bei fehlgeschlagenem Export und interne/externe/defekte/zyklische Links geprüft. Auch macOS-Pfadaliase (`/var` und `/private/var`) wurden getestet. Kein Gradle-Build der entpackten Kopie und keine Windows-Ausführung durchgeführt. Windows-Dateisystem- und Entpackerverhalten bleiben dort zu prüfen.

Durchgeführt auf macOS mit PowerShell 7.4.6 über .NET: Syntaxprüfung aller fünf Skripte mit dem PowerShell-Parser und 54 kontrollierte Funktionstests in temporären Projekten mit Leerzeichen im Pfad. Gradle wurde dabei durch ein Testdouble ersetzt; für den über .NET gestarteten Testhost wurde nur die Host-Ermittlung des Koordinators gemockt. Geprüft wurden unter anderem Reihenfolge, Shared genau einmal, Fehlercodes, fehlende/veraltete/verschachtelte Berichte, Zeitprotokolle, Generatorargumente, ID-Kollisionen und Aufräumen bei fehlenden Linkrechten. Manifest, Activity und beide Gradle-Dateien wurden zusätzlich bytegenau mit den Ergebnissen des Bash-Originals verglichen. UTF-8 ohne BOM, LF, optionale lokale SDK-Konfiguration und gemeinsam genutzte Links wurden geprüft.

Nach Ergänzung der betriebssystemspezifischen Wrapper-Auswahl wurden alle fünf Skripte mit PowerShell 7.6.9 erneut auf Syntax geprüft. Der echte Aufruf von `assembleDebug.ps1` unter macOS hat alle 17 App-Projekte erfolgreich gebaut.

**Keine Windows-Ausführung durchgeführt.** Windows-Linkrechte, native Batch-Aufrufe und Ctrl+C bleiben dort zu validieren.

Die Skripte sind für Windows vorgesehen. Ein Test auf macOS/Linux ersetzt keine Prüfung von `gradlew.bat`, Windows-Symbolic-Links und Ctrl+C unter Windows. Vor produktiver Verwendung unter Windows insbesondere prüfen:

1. Aufruf aus einem fremden Arbeitsverzeichnis und aus einem Checkout mit Leerzeichen.
2. Build-/Testfolge und Weitergabe eines von Gradle gelieferten Fehlercodes.
3. Abbruch beim ersten Fehler, Zeitprotokoll und Verhalten bei Ctrl+C.
4. Generator mit gültigem/ungültigem Namen, bestehendem Ziel, Application-ID-Kollision und fehlenden Linkrechten.
5. Ein erzeugtes Projekt in Android Studio öffnen und über `gradlew.bat` bauen.
