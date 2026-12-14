# AP 8b.4d/e – Didaktik und Kommentarformatierung

## Ausgangslage

Arbeitsbranch war `develop/teaching` mit HEAD `af234d53`. Der technische Referenzstand ist `31869ef3`. Der Eintrittsstand enthält die vorhandenen Änderungen aus AP 8b.3 bis AP 8b.4c. Für die Abnahme wurden diese Änderungen als eigener Stand gesichert. AGENTS.md und das technische Glossar bestimmen Terminologie, Formatierung und Prüfmaßstab. [AGENTS.md](../../AGENTS.md) · [Technisches Glossar](../00_Architecture/TechnicalGlossary_ger.md) · [Shared-Review](LanguageConsolidationReview8b2_ger.md) · [Didaktik AP 8b.4b](DidacticCommentReview8b4b_ger.md) · [Kommentarbreite AP 8b.4c](CommentWidthValidation8b4c_ger.md)

## Teil D – A5_11 als PL-Referenz

Die Prüfung umfasste 62 Kotlin-Dateien. Davon gehören 40 zu `main`, 17 zu den Unit-Tests und fünf zu den Android-Tests. In 18 Dateien wurden erklärungsbedürftige Übergänge ergänzt oder präzisiert. Acht bestehende Didaktik- und Lernzielblöcke wurden überarbeitet. Der KDoc zu `NewsReadModel` wurde präzisiert. Der Bestand umfasst weiterhin sechs KDocs. Die zweite Prüfung hat die Erläuterungen mit den aufrufenden Komponenten, Shared-Verträgen und den einschlägigen Assertions abgeglichen.

Die Suchoperation bleibt ein One-Shot Read. Jede gültige Suche erfasst ihren eigenen Text und startet eine Coroutine. Ältere Antworten können nach neueren eintreffen und deren Treffer ersetzen. Außerdem setzt jeder Abschluss dasselbe Ladeflag zurück. Das Mapping filtert leere und fehlende Artikel-URLs. Eine Prüfung des URL-Formats oder eine Deduplizierung der Treffer findet an dieser Stelle nicht statt. Diese Eigenschaften sind Beobachtungen zur bestehenden Implementierung.

### Vorher-Nachher-Beispiele

| Datei | Vorher | Nachher | Didaktischer Gewinn |
|---|---|---|---|
| `AppNavigation.kt` | Die Komponenten und der aktive Entry wurden benannt. | „Aktiv ist der oberste Entry des ausgewählten Backstacks.“ Verdeckte Entries behalten ihren Platz in der Historie. | Tab-Auswahl, Sichtbarkeit und Lebensdauer des Entries lassen sich getrennt verfolgen. |
| `AppNavigation.kt` | Back verwendete `PopReason.CANCEL`. | System Back poppt Details, wechselt am zweiten Root zum Start-Tab und kann am Start-Root die Activity beenden. | Die drei Fälle sind an den Operationen von `MultiNavigator` erkennbar. |
| `AppNavigation.kt` | Der Owner wurde als Tab des Backstacks bezeichnet. | Der EntryProvider bindet Callbacks an den ursprünglichen Owner und auslösenden Visit. | Die Prüfung verspäteter Callbacks lässt sich aus der Verdrahtung ableiten. |
| `NavigationKeys.kt` | `entryId` unterschied die Visits. | Ein NavKey hält auch das Modell und die Save-Option. Ein neuer Key erzeugt eine neue ID. | Fachliche Identität, Besuchsidentität und serialisierte Werte werden unterscheidbar. |
| `NewsViewModel.kt` | Der Screen meldete Eingaben über Intents zurück. | „Nur das ViewModel schreibt den UiState.“ Der Adapter sammelt den lesbaren StateFlow. | State Hoisting und Verantwortung für Zustandsänderungen erhalten einen konkreten Ort. |
| `NewsViewModel.kt` | Der Suchtext blieb bei der Verarbeitung erhalten. | Drei Schritte zeigen Normalisierung, Erfassung für den Request und `ensureActive` vor `update`. | Studierende können Request-Snapshot und aktuellen UiState auseinanderhalten. |
| `NewsReadModel.kt` | Der KDoc benannte den One-Shot Read. | Der KDoc begrenzt das Ergebnis auf die auf `Article` abbildbaren Treffer der angeforderten Seite. | Der Vertrag sagt aus, was ein erfolgreicher Request liefert. |
| `ArticleMapping.kt` | Die URL diente der Identifikation. | Die Prüfung behandelt fehlende und leere Werte. Das URL-Format wird dabei nicht validiert. | Der Kommentar beschreibt den tatsächlichen Filter und seine Grenze. |
| `ArticlesViewModel.kt` | Die bestätigte Aktion übergab eine URL an das Repository. | Der Löschwunsch wird als Effect transportiert. Nach der Bestätigung kommen aktualisierte Listenwerte aus dem Room-Flow. | Bestätigung, Schreiboperation, reaktiver Zustand und Erfolgsmeldung bleiben nachvollziehbar. |
| `ArticleViewModel.kt` | Save wurde einem lokalen Schreibzugriff zugeordnet. | Das Modell bleibt für den Visit fest. Save meldet sein Result als Effect, während der Visit offen bleibt. | Die Detailansicht benötigt für den Artikel keinen editierbaren UiState. |
| `ArticleAdapter.kt` | Save meldete sein Ergebnis als Effect. | Der EffectHandler sammelt den Effect aus dem Delegate. Der Host-Callback fordert die Snackbar über den Controller an. | Transport, Verarbeitung und sichtbarer Host werden entlang des Codes unterschieden. |
| `appModule.kt` | Überschriften kennzeichneten die Schichten. | Die Bindings teilen die Datenbank-Infrastruktur. Der ViewModelStore am Aufrufort bestimmt die Lebensdauer des ViewModels. | Die Koin-Definitionen werden mit App- und Entry-Lebensdauer verbunden. |
| `NavigationRestorationTest.kt` | Der Kommentar nannte das Serialisierungsformat. | Die Factory baut den Zustand neu auf. Assertions vergleichen Auswahl und NavKeys. | Der Test belegt State Restoration für diese Werte und trifft keine Aussage über frühere ViewModel-Instanzen. |
| `NewsNetworkIntegrationTest.kt` | Der Test beschrieb Deserialisierung und Authentifizierung. | Die Assertion am aufgezeichneten Request prüft `X-Api-Key` getrennt von der URL. | Die kontrollierte Prüfung des Request-Vertrags wird vom optionalen Live-Aufruf abgegrenzt. |

## Teil E – 80-Zeichen-Regel

Gemessen wurde jeweils die ganze physische Zeile einschließlich Einrückung und Kommentarzeichen. Die Ausgangswerte für A5_11 stammen aus dem gesicherten Stand nach Teil D. Die Spalte „Geändert“ zählt alle im jeweiligen Modul geänderten Kotlin-Dateien einschließlich der Catch-Formatierung.

| Modul | Kotlin-Dateien geprüft | Geändert | KDocs vorher → nachher | KDocs präzisiert | Didaktisch bearbeitete Kommentar-Tokens | Lernzielblöcke bearbeitet | Überbreit vorher | Umgebrochen | Ausnahmen | Maximalbreite vorher → nachher | Codekopien aktualisiert |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Shared | 130 | 90 | 137 → 137 | undefined | undefined | undefined | 443 | 441 | 2 | 159 → 131 | 28 |
| A5_11_NewsApiRetrofit | 62 | 42 | 6 → 6 | 1 | 57 | 8 | 120 | 113 | 7 | 114 → 104 | 2 |

Die 57 didaktisch bearbeiteten Kommentar-Tokens umfassen Ergänzungen und Ersetzungen. Ein KDoc oder Blockkommentar zählt jeweils als ein Token. Alle menschlich formulierten Kommentarzeilen halten die Grenze ein. Die Maximalbreiten der Tabelle schließen die folgenden technischen Ausnahmen ein.

| Datei und Zeile | Zeichen | Begründung |
|---|---:|---|
| [NewsResponseDto.kt · A5_11_NewsApiRetrofit · Zeile 12](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/NewsResponseDto.kt#L12) | 81 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsReadModelNetworkContractTest.kt · A5_11_NewsApiRetrofit · Zeile 58](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/readmodels/NewsReadModelNetworkContractTest.kt#L58) | 90 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsReadModelNetworkContractTest.kt · A5_11_NewsApiRetrofit · Zeile 60](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/readmodels/NewsReadModelNetworkContractTest.kt#L60) | 104 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsReadModelNetworkContractTest.kt · A5_11_NewsApiRetrofit · Zeile 62](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/readmodels/NewsReadModelNetworkContractTest.kt#L62) | 82 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsReadModelNetworkContractTest.kt · A5_11_NewsApiRetrofit · Zeile 66](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/readmodels/NewsReadModelNetworkContractTest.kt#L66) | 90 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsNetworkIntegrationTest.kt · A5_11_NewsApiRetrofit · Zeile 135](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/remote/NewsNetworkIntegrationTest.kt#L135) | 85 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NewsNetworkIntegrationTest.kt · A5_11_NewsApiRetrofit · Zeile 137](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/remote/NewsNetworkIntegrationTest.kt#L137) | 86 | JSON-Zeile eines deaktivierten Tests bleibt bytegenau erhalten. |
| [ConnectionChecker.kt · Shared · Zeile 56](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/ConnectionChecker.kt#L56) | 98 | Auskommentierte Kotlin-Anweisung oder Testsignatur bleibt bytegenau erhalten. |
| [NetworkExceptionMapper.kt · Shared · Zeile 63](../../Shared/src/main/java/de/rogallab/mobile/shared/data/network/NetworkExceptionMapper.kt#L63) | 131 | Ungeteilte Referenz-URL. |

## Try-Catch-Finally-Formatierung

Die Konvention steht unter den Kotlin-Regeln in AGENTS.md. `catch` und `finally` beginnen auf eigenen Zeilen. Catch-Parameter und ihre Referenzen folgen den Namen `cancelled`, `exception` und `throwable`. Ein unverändert weitergeworfener Coroutine-Abbruch steht in einem einzeiligen Catch-Block.

| Modul | Dateien mit Catch-Formatierung | Angepasste Try-Konstruktionen | Umbenannte Catch-Parameter | Mitumbenannte Referenzen |
|---|---:|---:|---:|---:|
| Shared | 11 | 19 | 7 | 6 |
| A5_01_PeopleRoom3 | 14 | 25 | 17 | 17 |
| A5_02_UsedCarsRoom3 | 26 | 53 | 46 | 37 |
| A5_10_PeopleRetrofit | 18 | 23 | 21 | 26 |
| A5_11_NewsApiRetrofit | 8 | 14 | 4 | 4 |

Zwei `return try`-Ausdrücke bleiben auf derselben Zeile. Die PSI-Prüfung wies nach, dass ein Umbruch nach `return` die syntaktische Bindung des Rückgabewerts ändert. Die `finally`-Klauseln stehen auch hier auf eigenen Zeilen. [AlogTest · Zeile 95](../../Shared/src/test/java/de/rogallab/mobile/shared/domain/utilities/AlogTest.kt#L95) · [BaseActivityTest · Zeile 57](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/BaseActivityTest.kt#L57)

## Technischer Nachweis

Der Lexer aus Kotlin-Compiler 2.4.21 prüfte 495 Kotlin-Dateien in den fünf Modulen. Die ausführbaren Tokens des Eintrittsstands stimmen mit `31869ef3` überein. Teil D und Teil E erhalten die Token-Typen, ihre Reihenfolge und ihren exakten Text. Bei Shared und A5_11 stimmt der um die Kommentarbereiche bereinigte ausführbare Quelltext bis zur separaten Catch-Formatierung auch in Einrückung und Zeilenumbrüchen mit dem technischen Referenzstand überein.

Für die Catch-Formatierung wurden nur die syntaktisch gefundenen Parameterdeklarationen und zugehörigen lokalen Referenzen im jeweiligen Catch-Block normalisiert. Das Verfahren prüft Namenskonflikte im lokalen Scope und vermeidet eine globale Ausnahme für Bezeichner. Nach dieser Normalisierung stimmen Lexer-Tokens und Kotlin-PSI-Baum überein. Damit bleiben Exception-Typen, Reihenfolge, Assertions, String-Literale, Logging-Texte und Fehlerbehandlung erhalten.

In Shared stimmt der normalisierte Kommentartext mit dem Eintrittsstand überein. In A5_11 stimmt er zwischen dem gesicherten Stand nach Teil D und der Endfassung überein. Technische Direktiven, KDoc-Referenzen und die auskommentierten Codebeispiele wurden geprüft. Die betroffenen XML-Dateien, Ressourcen und Dateiberechtigungen entsprechen dem Eintrittsstand.

64 vollständige Codekopien wurden anhand ihrer Quellen geprüft. 36 wurden samt SHA-256 aktualisiert, davon 28 aus Shared, zwei aus A5_11 und sechs aus den übrigen Referenzmodulen. Historische Berichte bleiben als Nachweise gültig. [Navigation](../03_Navigation3/SharedNavigationCodeExamples.md) · [Retrofit](../05_Retrofit/CodeExamples.md) · [Room und Retrofit](../11_ArchitectureComparison/RoomVsRetrofit.md) · [Quellenreferenzen](../05_Retrofit/SourceReferences.md)

## Build- und Testprüfung

Der Android-Test lief auf `Pixel_10` über `emulator-5554` mit API-Level 37. Die Testergebnisse stammen aus frisch geschriebenen XML-Dateien des abschließenden Laufs.

| Befehl | Exit-Code | Laufzeit | Taskstatus | Bestanden | Fehler | Skips | Frische XML-Dateien |
|---|---:|---:|---|---:|---:|---:|---:|
| `./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug --console=plain` | 0 | 2,4 s | UP-TO-DATE | – | 0 | 0 | 0 |
| `./gradlew -p A5_01_PeopleRoom3 :assembleDebug --console=plain` | 0 | 0,4 s | UP-TO-DATE | – | 0 | 0 | 0 |
| `./gradlew -p A5_02_UsedCarsRoom3 :assembleDebug --console=plain` | 0 | 1,7 s | UP-TO-DATE | – | 0 | 0 | 0 |
| `./gradlew -p A5_10_PeopleRetrofit :assembleDebug --console=plain` | 0 | 1,6 s | UP-TO-DATE | – | 0 | 0 | 0 |
| `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug --console=plain` | 0 | 1,6 s | UP-TO-DATE | – | 0 | 0 | 0 |
| `./gradlew -p A5_11_NewsApiRetrofit :testDebugUnitTest --rerun --console=plain` | 0 | 4,3 s | ausgeführt | 57 | 0 | 0 | 11 |
| `./gradlew -p A5_11_NewsApiRetrofit :connectedDebugAndroidTest --rerun --console=plain` | 0 | 57,6 s | ausgeführt | 17 | 0 | 2 | 1 |

Die erste Build-Runde kompilierte die Module erfolgreich. Die fünf Debug-Build-Prüfungen im abschließenden Lauf meldeten `UP-TO-DATE`. Unit- und Android-Test-Tasks wurden mit `--rerun` ausgeführt. Beim ersten Versuch wurde wegen der Auswertung des ADB-Ausgabeformats kein Android-Gradle-Task gestartet. Die Geräteabfrage wurde korrigiert, bevor der abschließende Lauf startete.

Die 57 Unit-Tests und 17 Android-Tests waren erfolgreich. Ausschließlich die zwei optionalen Methoden in `NewsApiLiveIntegrationTest` wurden wegen des fehlenden Opt-in übersprungen. Die Summe der sieben Task-Laufzeiten beträgt 69,6 Sekunden.

## Abschlusskontrolle und Abnahme

`git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` wurden geprüft. A5_01, A5_02 und A5_10 erhielten in diesem Arbeitspaket ausschließlich die freigegebene Catch-Formatierung. Die übrigen 13 Lehrprojekte und vorhandenen Prüfberichte entsprechen bytegenau dem Eintrittsstand. Die vorbestehenden Änderungen sind erhalten.

Der Stand ist zur fachlichen Abnahme geeignet. Die überlappenden Suchoperationen und die Grenzen der URL-Prüfung sind als Eigenschaften des aktuellen Codes erläutert. Die verbleibenden Breitenüberschreitungen betreffen ausschließlich technische Beispiele und eine Referenz-URL.
