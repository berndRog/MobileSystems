# AP 8a.2 – Gezielte Stabilisierung der Android-Tests in A5_02

In AP 8a.1 ergab die Vergleichsmatrix **58/54/4/0**. In AP 8a.2 ergab dieselbe Matrix **58/58/0/0**. Die Zahlen stehen jeweils für Tests, bestanden, Fehler und Skips.

## Ausgangspunkt und Fehlerbefund

Der versionierte Ausgangsstand war `b19d27aa` auf `develop/navigation3`, identisch mit dem lokalen Remote-Tracking-Ref. Das Arbeitsverzeichnis enthielt bereits den AP-8a.1-Bericht und sein Archiv. Deren SHA-256-Werte wurden vor und nach den Änderungen geprüft. [Ursachenanalyse](NavigationTestStabilityAnalysis8a1.md) · [AP-8a.1-Nachweise](NavigationTestStabilityEvidence8a1.zip)

Drei Läufe aus AP 8a.1 scheiterten nach dem Scrollen an `assertIsDisplayed`, bevor der Save-Tap ausgeführt werden konnte. Beim vierten Fehler fehlten der Erfolgseffect und der Pop. Im Timeout-Dump lag der Save-Button vollständig unterhalb des durch die IME verkleinerten Viewports. Die Lücke in der Testsynchronisation ist im ursprünglichen Ablauf konkret erkennbar. Er setzte Text mit Fokus, scrollte sofort im aktuellen Viewport und prüfte weder abgeschlossene Insets noch die gesamte Trefferfläche. Die exakte Lage des Buttons zum früheren Tapzeitpunkt und ein eventueller Anteil des alten Testhosts lassen sich aus dem späteren Dump allein nicht ableiten. Die Änderungen an Host und Synchronisation wurden gemeinsam validiert. Ein Defekt bei stabilem IME-Layout, ein fehlerhafter fachlicher Save oder ein Fehler der Shared-Navigation ist aus diesen Befunden weiterhin nicht nachgewiesen.

Der historische „Test Car“-Timeout lag vor der Navigation zum Fahrzeug. Der Pfad bestand schon in AP 8a.1 achtmal. AP 8a.2 beobachtet die davorliegenden Zustände einzeln, damit ein künftiger Fehler beim Verkäufer-Button, beim Read oder beim Sheet erkennbar wird. Der historische Auslöser bleibt offen.

## Änderungen und erhaltene Prüfziele

Die einzige geänderte Testquelle ist [AppNavigationLayoutTest.kt](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt). SHA-256 des geprüften Stands `9e36c4507eecd683450308cdc91f5dffa799005512a158d17bb5c37017ebf20f`.

| Funktion | Änderung und Begründung | Erhaltenes Prüfziel |
|---|---|---|
| `setUp` | `createAndroidComposeRule<ComponentActivity>()` erlaubt Zugriff auf das Testfenster. `enableEdgeToEdge()` und `SOFT_INPUT_ADJUST_RESIZE` gleichen es der produktiven Activity an. Der Resize-Modus entspricht dem bestehenden Manifest. Der lokale Testinhalt, die Compose-v2-Rule und die Koin-Fixtures bleiben erhalten. | Dasselbe Scaffold und dieselbe Insets-Consumption werden mit einem vergleichbaren Window-Vertrag ausgeführt. |
| `clickSave`, `scrollAndTouch` | Der Text plus Click Action wählt den Formularbutton, dessen Toolbar-Pendant nur eine Content Description hat. Bei sichtbarer IME prüft der Test den Fokus des vorgesehenen Feldes, die Sichtbarkeit der IME und positive Insets. Bei versteckter IME prüft er Sichtbarkeit und Null-Inset. Anfang, aktueller und Zielwert müssen übereinstimmen. Der gemessene Scroll-Parent muss am aus Fensterhöhe und wirksamem Bottom-Inset berechneten Rand enden. Nach dem Scrollen folgen erneute Prüfung, Vergleich der geclippten mit den ungeclippten Bounds und Prüfung des Enabled-Zustands. | Ein einzelner realer Touch-Tap trifft den vollständig sichtbaren Formularbutton. Beim Save-/IME-Test bleibt die IME bis zur Aktion geöffnet. |
| `allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar`, `LayoutData` | Die Fixture erfasst Repository-Beginn und erfolgreichen Abschluss mit Fachbereich und ID. Ein kontrolliertes Gate hält das Result bis zur Prüfung des erwarteten Aufrufs zurück. Danach wartet eine gemeinsame Bedingung auf Abschluss, zurückgekehrten Listen-FAB und sichtbare Erfolgsmeldung im SnackbarHost. Pro Editor wird jeweils genau ein Write geprüft. | Person, Car und TDrive speichern über Touch, poppen zur richtigen Liste und zeigen die konkrete Meldung über FAB und Bottom Navigation. Der Test prüft weiterhin die Geometrie, das Verschwinden der Snackbar und insgesamt drei Writes. |
| `personToCarAndBackKeepsThePersonDraftInItsOriginalHistory` | Nach der Draft-Eingabe und Fokusprüfung schließt der Test die IME bewusst. Der Verkäufer-Button wird erst im wiederhergestellten Viewport getippt. Der Test prüft Verkäufer-ID im Read, sichtbaren Sheet-Titel, aktive Fahrzeugzeile im Dialog, danach Fahrzeug-Read und geladenen Hersteller. | Der originale Person-Visit bleibt mit demselben ViewModel und Draft erhalten. Back kehrt zum Personenformular zurück, Cancel zur Personenliste, der reguläre Cars-Tab bleibt separat. Der Test prüft null begonnene und null abgeschlossene Writes. |
| `savingKeepsToolbarsVisible…`, `validationSnackbarRemainsAboveKeyboardOnPersonForm` | Dieselbe Bedienhilfe prüft den vorgesehenen IME-Zustand. Der Busy-Test wartet auf den gezählten Schreibbeginn. | Deaktivierte Toolbar, sichtbares Saving, blockiertes Back und präsentierte Validierungs-Snackbar oberhalb der IME bleiben geprüft. |
| `withLayoutDiagnostics` | Fängt einen Fehlschlag noch im Testkörper ab und protokolliert IME/Insets, Fixture-Zähler und die Semantics-Roots vor dem Activity-Abbau. Die ursprüngliche Exception wird weitergegeben. | Je nach Fehler lässt sich die Stufe von Layout, Persistenz und Anzeige unterscheiden. |

Produktive Window-Einstellungen stammen aus [MainActivity.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/MainActivity.kt) und [AndroidManifest.xml](../../A5_02_UsedCarsRoom3/src/main/AndroidManifest.xml). Der Testhost verwendet weiterhin isolierte Fixture-Daten. Er ist eine Prüfung des Scaffold-Verhaltens mit demselben Fenstervertrag, keine Prüfung des Launchers oder der produktiven Datenbankinitialisierung.

### Didaktische Erkenntnis für Compose-/IME-Tests

Ein Semantics Node kann existieren, während seine Touch-Fläche unterhalb des Scroll-Viewports liegt. Compose Idle und der Android-Insets-Übergang beschreiben unterschiedliche Zustände. Für einen realen Touch-Test sind die wirksamen Insets, das dazu gemessene Layout und eine vollständig sichtbare Trefferfläche die prüfbaren Voraussetzungen. Eine zustandsbasierte Prüfung nach dem Tap sollte die Annahme der Aktion und ihr Ergebnis auseinanderhalten. Bei flüchtigen Meldungen gehört die Sichtbarkeitsprüfung in denselben Wartepfad wie der Destinationswechsel.

Die vorhandenen Lehrmaterialien enthalten zu dieser A5_02-Suite Quellenverweise und historische Ergebnisse, aber keine vollständige Codekopie. Der neue Bericht verweist auf den geprüften Quellstand und enthält seine Prüfsumme. Die Testanforderungen wurden hier dokumentiert. Die bestehenden AGENTS.md-Regeln zu kontrollierten Gates, künstlichen Verzögerungen und Timeout-Erhöhungen decken den Prüfablauf ab.

## Geräteläufe und Modulprüfung

Die Matrix lief seriell auf `Pixel_10` (`emulator-5554`, Android 17 / API 37.2) mit unveränderten Geräteeinstellungen und Gradle-Abhängigkeiten. Verwendet wurde `./gradlew -p A5_02_UsedCarsRoom3 :connectedDebugAndroidTest --rerun --console=plain -Pandroid.testInstrumentationRunnerArguments.class=<Selektor>`. `save` und `path` selektieren jeweils eine Methode, `class` die vollständige Klasse. Das Archiv enthält die jeweils frisch erzeugten XML-Berichte, Prozessdaten und Logs. [Geräteläufe und Modulprüfung](NavigationTestStabilityEvidence8a2.zip) mit SHA-256 `d979ab2447094b8bc0a8cb79e6a718769afc0ad0e6a0901f9e952f623cb981cc`.

| Lauf | Start (CET) | Dauer | Tests | OK | Fehler | Skips | Exit | Task |
|---|---|---:|---:|---:|---:|---:|---:|---|
| save-01 | 14:45:57 | 22,409 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| save-02 | 14:46:19 | 21,744 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| save-03 | 14:46:41 | 22,011 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| save-04 | 14:47:03 | 22,057 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| save-05 | 14:47:25 | 22,071 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| path-01 | 14:47:47 | 7,681 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| path-02 | 14:47:55 | 7,520 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| path-03 | 14:48:02 | 7,595 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| path-04 | 14:48:10 | 7,669 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| path-05 | 14:48:18 | 8,133 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| class-01 | 14:48:26 | 90,644 s | 16 | 16 | 0 | 0 | 0 | ausgeführt |
| class-02 | 14:49:56 | 93,937 s | 16 | 16 | 0 | 0 | 0 | ausgeführt |
| class-03 | 14:51:30 | 90,973 s | 16 | 16 | 0 | 0 | 0 | ausgeführt |

### Vollständige A5_02-Prüfung

`assembleDebug` endete erfolgreich. Das Unit-Ergebnis ist **237/237/0/0**, das Android-Ergebnis **28/28/0/0** (Tests / OK / Fehler / Skips). Die Unit- und Android-Tasks verwendeten `--rerun`. Die Laufzeit bezeichnet den gesamten Gradle-Aufruf. Abhängige Build-Tasks konnten aktuell sein.

| Gradle-Task | Start (CET) | Dauer | Tests | OK | Fehler | Skips | Exit | Task |
|---|---|---:|---:|---:|---:|---:|---:|---|
| assembleDebug | 14:53:01 | 1,241 s | – | – | – | – | 0 | UP-TO-DATE |
| testDebugUnitTest | 14:53:03 | 7,277 s | 237 | 237 | 0 | 0 | 0 | ausgeführt |
| connectedDebugAndroidTest | 14:53:10 | 105,296 s | 28 | 28 | 0 | 0 | 0 | ausgeführt |

### Vorläufe außerhalb der Abnahmematrix

Der erste Codeentwurf verwendete `isFocused` fälschlich als Methode von `SemanticsNodeInteraction`. Der Kotlin-Build erkannte den Fehler vor der Geräteausführung. Nach der Korrektur nutzt der Test den Compose-Semantics-Matcher auf dem konkreten Node. Die beiden anschließenden Geräte-Vorläufe sind separat erfasst.

| Vorlauf | Start (CET) | Dauer | Tests | OK | Fehler | Skips | Exit | Task |
|---|---|---:|---:|---:|---:|---:|---:|---|
| Compile-Vorlauf / save-01 | 14:43:28 | 1,617 s | – | – | – | – | 1 | Task nicht erreicht |
| Compile-Vorlauf / path-01 | 14:43:30 | 0,773 s | – | – | – | – | 1 | Task nicht erreicht |
| Geräte-Vorlauf / save-01 | 14:44:13 | 23,718 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |
| Geräte-Vorlauf / path-01 | 14:44:37 | 7,878 s | 1 | 1 | 0 | 0 | 0 | ausgeführt |

## Freigabe und Git-Abschluss

Die Stabilisierung ist für AP 8a.3 abnahmefähig. Die ursprüngliche Matrix ist komplett erfolgreich, ebenso die vollständige Modulprüfung. Die Freigabe für den Merge folgt nach der projektübergreifenden Abnahme. Die Matrix prüft die reale Bedienbarkeit unter den jetzt beobachteten Vorbedingungen. Sie rekonstruiert den historischen Touch-Zeitpunkt nicht. Geräte mit anderer IME, Displaygröße oder Insets-Implementierung bleiben Bestandteil der allgemeinen Plattformabdeckung. Für einen erneuten Fehler stehen die Diagnosedaten vor dem Teardown bereit.

Die Git-Abschlusskontrolle umfasst Status, Diffstatistik, `diff --check`, Dateiliste, neue Dateien und die letzten drei Commits. Die einzige Änderung am versionierten Bestand ist die genannte Android-Testdatei. Neu sind der Bericht und das AP-8a.2-Nachweisarchiv zusätzlich zu den vorhandenen AP-8a.1-Dateien. HEAD bleibt bei `b19d27aa`.
