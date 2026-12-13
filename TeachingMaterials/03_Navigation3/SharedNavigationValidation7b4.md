# AP 7b.4 – abschließende Abnahme der Shared-Navigation

Historischer Prüfbericht: Die damalige Regel englischer Codekommentare wurde in AP 8b durch deutsche Kommentare ersetzt. Die hier dokumentierten technischen Laufdaten und Ergebnisse bleiben unverändert. Aktueller Sprachstand: [AP 8b](../10_Testing/LanguageConsolidationValidation_ger.md).

Stand: 13.12.2026. Geprüfter, noch nicht committierter Arbeitsstand auf Basis von `61f1feb3`, Branch `develop/navigation3`.

## Ergebnis und Git-Ausgangspunkt

Der Ausgangsarbeitsbaum war sauber. HEAD und origin/develop/navigation3 standen auf 61f1feb3; die vorherige Multiple-Migration war committed. AGENTS.md und die vorhandenen Architektur-, Implementierungs- und Prüfunterlagen wurden gelesen.

Die Shared-Navigationsauslagerung ist abschließend konsolidiert. Es gibt genau 13 technische Kotlin-Dateien und in jeder der fünf migrierten Referenzanwendungen ausschließlich NavigationKeys.kt und comp/AppNavigation.kt. Die Architektur wurde nicht neu entwickelt.

Alle 18 aktuellen Modulprüfungen sind erfolgreich: sechs Builds, sechs tatsächlich ausgeführte Unit-Test-Tasks und sechs Android-Testläufe auf dem vorhandenen Pixel_10-AVD (Android 17). Keine neuen Testfehler. Vier vorhandene opt-in Live-NewsAPI-Tests wurden erwartungsgemäß übersprungen.

## Endgültige Architektur und Sichtbarkeit

| Variante | Komponenten |
|---|---|
| Gemeinsam (3) | BackStackOperations, NavigationAnimations, PopReason |
| Single (3) | SingleNavigationState, SingleNavigator, SingleNavDisplay |
| Multiple (7) | MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey, AppBottomNavigation |

Die Packages liegen unter de.rogallab.mobile.shared.ui.navigation, .single und .multiple. Konkrete Keys, Serializable-Klassen, Fachparameter, Visit-Identität, Icons, Resource-Getter und Tab-Reihenfolge bleiben lokal.

Öffentlich sind konfigurierte Factories, lesende State-Abfragen, bewachte Navigator-Operationen und stateless Displays/BottomNavigation. State-Konstruktoren, mutable Backstacks, der interne Auswahlzustand, PopReason-Setter und technische Mutationshelfer bleiben internal. Die öffentliche rememberNavKey-Auswahlfactory ist der vorgesehene eigenständige Serialisierungsbaustein; sie eröffnet keinen Zugriff auf den internen Auswahlzustand eines vorhandenen MultiNavigationState.

Die Abschlusskontrolle findet keine lokalen technischen Deklarationen, veralteten lokalen Technik-Imports, TypeAliases, Kompatibilitäts-Wrapper oder unnötigen öffentlichen Mutationshelfer. Im gesamten Shared-Produktionscode gibt es keine Imports konkreter App-Packages. Innerhalb der Shared-Navigation bestehen keine Koin-, Globals-, AppTiming-, Repository- oder fachlichen ViewModel-Abhängigkeiten.

| Anwendung | Lokaler Navigationsbestand | Tatsächlich ausgeführte App-Key-Restoration |
|---|---|---:|
| A5_01_PeopleRoom3 | NavigationKeys.kt; comp/AppNavigation.kt | 2 Fälle |
| A5_02_UsedCarsRoom3 | NavigationKeys.kt; comp/AppNavigation.kt | 4 Fälle |
| A5_10_PeopleRetrofit | NavigationKeys.kt; comp/AppNavigation.kt | 2 Fälle |
| A5_11_NewsApiRetrofit | NavigationKeys.kt; comp/AppNavigation.kt | 3 Fälle |
| A5_12_NewsApiPagingRetrofit | NavigationKeys.kt; comp/AppNavigation.kt | 3 Fälle |

Alle 14 App-Key-Restoration-Fälle waren erfolgreich. StateRestorationTester ist weiterhin kein vollständiger Process-Death-Nachweis.

## Verhaltensneutrale Quellcodekorrekturen

Alle 13 technischen Dateien wurden gelesen und anhand AGENTS.md geprüft: Namen, Drei-Leerzeichen-Einrückung, mehrzeilige Deklarationen bei mehreren Parametern, Trailing Commas, lesbare Argumentübergabe, englische Codekommentare, deutsche Lernzielblöcke und interne Mutation.

Korrigiert wurden ausschließlich Kommentare:

- BackStackOperations: allgemeine Root-Destination statt der unnötigen Einschränkung auf eine Listen-Destination.
- MultiNavigationState: feste Kompositionsreihenfolge ohne historischen Referenzvergleich beschrieben.
- MultiNavigator: veralteten Vergleich mit einem Android-Rezept durch die tatsächliche Reselect-Regel ersetzt.
- RememberNavKey: ausstehende Arbeitspaket-Ankündigung durch die bestehende modulübergreifende Restoration-Prüfung ersetzt.
- PopReason: fehlenden deutschen Didaktik-/Lernzielblock ergänzt.

Ein Vergleich der Kotlin-Tokens nach Entfernen von Kommentaren und Whitespace bestätigt in allen fünf geänderten Dateien unveränderten ausführbaren Code. Keine fachlichen Kotlin-Dateien und keine Testquellen wurden geändert. Keine Bibliotheksversion, Gradle-Datei, Convention- oder projektübergreifende Build-/Testskriptdatei wurde verändert.

## Testziele und Konsolidierung

[Die aktuelle Testzuordnung](SharedNavigationMigrationPlan.md) führt alle 46 tatsächlich vorhandenen ursprünglichen Navigationstestdateien aus c458552e auf existierende zentrale beziehungsweise app-spezifische Nachfolger zurück.

| Prüfziel | Zentraler Nachweis | Verbleibende fachliche Integration |
|---|---|---|
| Root, Owner, aktive Visits, alte/verspätete Callbacks, PopReason, System Back | BackStackOperationsTest, SingleNavigatorTest, MultiNavigatorTest | Closing, Save/Cancel und Root-Exit in Apps |
| Reaktive unveränderbare Ansichten und Konfiguration | SingleNavigationStateTest, MultiNavigationStateTest | Aktiver Entry wird im komponierten Inhalt abgefragt |
| Typisierte Auswahl, Fallback, beschädigte Daten, vollständige Historien | RememberNavKeyTest und beide zentralen Restoration-Suiten | Echte App-Serializer in allen fünf Anwendungen |
| Eigene Decorators, Saveable State, Scroll und ViewModelStore | SingleNavDisplayTest, NavigationEntriesTest, MultiNavDisplayTest | Formzustände und fachbereichsübergreifende Pfade |
| Store-Freigabe nach Pop und frischer neuer Besuch | Zentrale Display-/Entries-Tests | Eigenständige Editor-Sessions bleiben lokal |
| Predictive Back, Abbruch und Abschluss | Unveränderte Transitionen und Display-Verdrahtung | Tatsächliche Gesten-/Closing-Integration in den Apps |
| BottomNavigation | TopLevelKeyTest und AppBottomNavigationTest | Konkrete Keys, Icons, Labels, Reihenfolge und Listenslots |
| Paging, Snackbar-Actions, IME/FAB | Keine fachlichen Verantwortlichkeiten in Shared-Navigation | Vorhandene tatsächliche App-/Paging-Harnesses |

Die 13 zentralen Navigationstestklassen und ihre vier getrennten Unit-/Android-Fixture-Dateien bleiben erhalten. Keine Assertions wurden abgeschwächt, entfernt oder durch künstliche Delays/Timeout-Erhöhungen angepasst.

A5_12 hat die tatsächlichen Paging-Prüfungen auf JVM und Gerät bestanden: loadedPagesAndScrollPositionSurviveArticleAndTabChanges_withoutNewRequests, auf JVM zusätzlich bothOpenArticleStacksRetainTheirVisitsAndModels_withoutRestartingPaging, auf Gerät zusätzlich initialer Fehler/Retry/erneute gleiche Suche. Request-Listen, geladene Seiten, spätere Scrollpositionen und pagerStarts = 1 bleiben die bestehenden Assertions. Es wurde kein zusätzlicher Pager oder Collector eingeführt.

## Vollständige aktuelle Modulprüfungen

Jede Tabellenzeile ist ein separat ausgeführter Prozess mit separat gemessener Dauer und aktuellem Exit-Code. Für Unit- und Android-Test-Tasks wurde die vorhandene Gradle-Task-Option --rerun verwendet, damit keine alten UP-TO-DATE-/Cache-Ergebnisse als neue Testausführung erscheinen.

Die aktuellen Task-Ausgaben enthalten bei allen zwölf Testaufrufen jeweils den tatsächlichen Task ohne UP-TO-DATE oder FROM-CACHE. Andere Build-Tasks waren teilweise UP-TO-DATE; assembleDebug ist eine erfolgreiche Prüfung des aktuellen Builds, keine Behauptung eines vollständigen Clean-Rebuilds. Es wurden keine Build-/Testskripte geändert.

| Modul / Befehl | Dauer | Tests | OK | Fehler | Skipped | Exit |
|---|---:|---:|---:|---:|---:|---:|
| Shared: `./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug` | 3,548 s | – | – | – | – | 0 |
| Shared: `./gradlew -p A5_01_PeopleRoom3 :Shared:testDebugUnitTest --rerun` | 6,694 s | 203 | 203 | 0 | 0 | 0 |
| Shared: `./gradlew -p A5_01_PeopleRoom3 :Shared:connectedDebugAndroidTest --rerun` | 54,234 s | 55 | 55 | 0 | 0 | 0 |
| A5_01_PeopleRoom3: `./gradlew -p A5_01_PeopleRoom3 :assembleDebug` | 2,025 s | – | – | – | – | 0 |
| A5_01_PeopleRoom3: `./gradlew -p A5_01_PeopleRoom3 :testDebugUnitTest --rerun` | 5,060 s | 112 | 112 | 0 | 0 | 0 |
| A5_01_PeopleRoom3: `./gradlew -p A5_01_PeopleRoom3 :connectedDebugAndroidTest --rerun` | 50,092 s | 20 | 20 | 0 | 0 | 0 |
| A5_02_UsedCarsRoom3: `./gradlew -p A5_02_UsedCarsRoom3 :assembleDebug` | 3,969 s | – | – | – | – | 0 |
| A5_02_UsedCarsRoom3: `./gradlew -p A5_02_UsedCarsRoom3 :testDebugUnitTest --rerun` | 6,172 s | 237 | 237 | 0 | 0 | 0 |
| A5_02_UsedCarsRoom3: `./gradlew -p A5_02_UsedCarsRoom3 :connectedDebugAndroidTest --rerun` | 100,659 s | 28 | 28 | 0 | 0 | 0 |
| A5_10_PeopleRetrofit: `./gradlew -p A5_10_PeopleRetrofit :assembleDebug` | 3,808 s | – | – | – | – | 0 |
| A5_10_PeopleRetrofit: `./gradlew -p A5_10_PeopleRetrofit :testDebugUnitTest --rerun` | 4,665 s | 132 | 132 | 0 | 0 | 0 |
| A5_10_PeopleRetrofit: `./gradlew -p A5_10_PeopleRetrofit :connectedDebugAndroidTest --rerun` | 58,856 s | 22 | 22 | 0 | 0 | 0 |
| A5_11_NewsApiRetrofit: `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug` | 3,551 s | – | – | – | – | 0 |
| A5_11_NewsApiRetrofit: `./gradlew -p A5_11_NewsApiRetrofit :testDebugUnitTest --rerun` | 4,726 s | 57 | 57 | 0 | 0 | 0 |
| A5_11_NewsApiRetrofit: `./gradlew -p A5_11_NewsApiRetrofit :connectedDebugAndroidTest --rerun` | 60,766 s | 19 | 17 | 0 | 2 | 0 |
| A5_12_NewsApiPagingRetrofit: `./gradlew -p A5_12_NewsApiPagingRetrofit :assembleDebug` | 4,015 s | – | – | – | – | 0 |
| A5_12_NewsApiPagingRetrofit: `./gradlew -p A5_12_NewsApiPagingRetrofit :testDebugUnitTest --rerun` | 11,097 s | 80 | 80 | 0 | 0 | 0 |
| A5_12_NewsApiPagingRetrofit: `./gradlew -p A5_12_NewsApiPagingRetrofit :connectedDebugAndroidTest --rerun` | 66,654 s | 21 | 19 | 0 | 2 | 0 |

| Testart | Tests | OK | Fehler | Skipped |
|---|---:|---:|---:|---:|
| Unit | 821 | 821 | 0 | 0 |
| Android | 165 | 161 | 0 | 4 |

Alle Zahlen stammen aus den aktuellen JUnit-XML-Ergebnissen. Die Android-Tests wurden tatsächlich auf Pixel_10 ausgeführt, nicht nur als Test-APKs gebaut. Shared wurde wie vorgesehen über den A5_01-Build mit :Shared:-Tasks geprüft.

Die jeweils zwei Skips in A5_11/A5_12 sind die unveränderten NewsApiLiveIntegrationTests: validKey_realResponseIsDeserializedAndMapped und invalidKey_http401RetainsCauseAndResolvesLocalizedMessage. Grund: Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly. Opt-in, Schlüssel- und Netzwerkvoraussetzungen wurden nicht verändert.

## Verbleibende Risiken und Testbefunde

In AP 7b.4 trat kein Testfehler auf; alle Prozesse endeten mit Exit 0. Es waren keine diagnostischen Wiederholungen oder spekulativen Reparaturen erforderlich.

Der bekannte A5_02-Test allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar bestand im aktuellen Gesamtlauf. Seine beiden unterschiedlichen früheren Fehler aus AP 7b.3 (Save-Komponente nicht sichtbar; anschließend im isolierten Lauf fehlende Erfolgsnachricht) bleiben im [historischen Bericht](SharedNavigationValidation7b3.md) dokumentiert. Ein erfolgreicher aktueller Lauf beweist keine behobene Ursache. Gezielte Ursachenuntersuchung bleibt AP 8a.

Bestehende technische Grenzen wurden nicht funktional geändert:

- Caller müssen konfigurierte TopLevelKeys verwenden; MultiNavigator validiert unbekannte Auswahl-/Owner-Keys nicht zusätzlich. Ungültige Eingaben können am getValue-Zugriff scheitern. Die vorhandenen Apps liefern ihre statischen konfigurierten Keys.
- Der Test wertgleicher Keys in verschiedenen Ownern prüft die dekorierte Entry-Liste. Gleichzeitiges Rendern exakt derselben Content-/Visit-Identität in zwei Szenen ist keine Zusicherung; reale neue Besuche erhalten neue IDs.
- Restoration ist Saveable-State-Restore; keine Zusicherung vollständiger Process-Death-Wiederherstellung von ViewModels oder im Speicher gehaltenen Paging-Seiten.
- Die vorhandene ältere StateRestorationTester-/Compose-Test-API meldet weiterhin ihre Deprecation-Warnung. Kein Bibliotheks-/Framework-Update war Teil der Abnahme.

Diese Voraussetzungen und Grenzen sind keine in AP 7b.4 neu eingeführten Features oder behobenen Fehler.

## Abschließende Vereinfachungsbilanz

Einheitliche Zählregel: tatsächliche .kt-Dateien, physische Zeilen einschließlich Packages, Imports, Kommentaren und Leerzeilen; splitlines(). Historischer Ausgang: c458552e vor AP 7b.1. Gezählt werden ausschließlich die fünf migrierten Referenzanwendungen und ihre Shared-Navigation; A5_13 ist ausgeschlossen.

| Produktionsbereich | Vor AP 7b.1 | Nach AP 7b.3 | Endstand AP 7b.4 |
|---|---:|---:|---:|
| Technische Dateien | 42 | 13 | 13 |
| Technische Kotlin-Zeilen | 2.388 | 761 | 768 |
| Anwendungsspezifische Dateien | 10 | 10 | 10 |
| Gesamte Navigation mit Keys/AppNavigation: Dateien | 52 | 23 | 23 |
| Gesamte Navigation mit Keys/AppNavigation: Zeilen | 3.347 | 1.751 | 1.758 |

Die erwarteten 42 → 13 technischen Dateien sind bestätigt. Die historische Bilanz 2.388 → 761 ist anhand des AP-7b.3-Stands ebenfalls bestätigt. Im endgültigen Dateizeilenbestand kommen sieben ausschließlich didaktische Zeilen bei PopReason hinzu: 761 → 768. Der ausführbare Kotlin-Code bleibt unverändert. Die endgültige physische Einsparung beträgt somit 29 technische Dateien und 1.620 technische Zeilen; mit Integrationscode 1.589 Zeilen.

Testbilanz getrennt: 46 → 37 Navigations-Test-/Fixture-Dateien und 8.502 → 6.828 physische Kotlin-Zeilen, also −9 Dateien / −1.674 Zeilen gegenüber c458552e. Aktuell sind davon 17 zentrale Test-/Fixture-Dateien und 20 app-spezifische Dateien. In AP 7b.4 wurden keine Testquellen verändert.

Lehrmaterialien sind Markdown-Dokumentation und werden weder als technische Kotlin-Dateien noch als Produktionszeilen gezählt. Frühere doppelte technische Dateien sind auch außerhalb der lokalen Navigationsverzeichnisse nicht mehr vorhanden.

## Dokumentations- und Quellenprüfung

- SharedNavigationDesign beschreibt ausschließlich den implementierten Stand, öffentliche Verträge, Modulgrenzen, Lebensdauer und bestehende API-Voraussetzungen; historische Schritte sind kurz als solche benannt.
- SharedNavigationCodeExamples enthält 38 vollständige aktuelle Quellcodekopien: 13 Komponenten, fünf AppNavigation-Implementierungen, 13 zentrale Testsuiten, zwei logisch zusammengehörige Fixture-Beispiele und fünf lokale Restoration-Suiten. Pfade, Quelltext und SHA-256 wurden gegen die tatsächlichen Dateien geprüft.
- SharedNavigationDiagrams enthält elf kompakte aktuelle Mermaid-Diagramme, UI-/Navigation blau. Veraltete temporäre lokale Kopien und zusätzliche Zwischenstandsdiagramme sind entfernt.
- SharedNavigationMigrationPlan enthält die vollständige Zuordnung aller 46 ursprünglichen Tests, aktuelle Nachfolger, Prüfziele und abgeschlossene Implementierungsschritte.
- SharedNavigationValidation7b2 wurde von Gesprächs-/Skriptfragmenten und doppelten Abschnitten bereinigt (2.134 → 136 Zeilen). Die fünf ursprünglichen Tabellen wurden vor/nach der Bereinigung per SHA-256 exakt verglichen und unverändert erhalten. Historische Testergebnisse, Dauern und Exit-Codes wurden nicht neu geschrieben.
- Die Tabellen von SharedNavigationValidation7b3 bleiben ebenfalls exakt erhalten. Ein historischer Hinweis dokumentiert die inzwischen erfolgte AP-7b.2-Bereinigung; aktuelle Ergebnisse bleiben getrennt.
- SourceIndex, Navigation3-README, beide Shared-READMEs und beide READMEs aller fünf Referenzanwendungen sind konsolidiert. Navigationsbezüge im Retrofit-Thema und Room-/Retrofit-Vergleich wurden nachgeführt.
- Alle 29 bestehenden vollständigen Quellcodekopien im Retrofit- und Room-/Retrofit-Material stimmen weiterhin mit Quellen und Prüfsummen überein. Historische REST-Validierungsergebnisse bleiben historische Angaben.

Keine veraltete Entwurfsimplementierung wird als parallele aktuelle Referenz gepflegt. Die Git-Historie bewahrt frühere Entwürfe. Die ausführliche themenübergreifende Aufbereitung bleibt AP 9 vorbehalten.

## AGENTS.md

Die bereits implementierte zentrale Single-/Multiple-Architektur ist in AGENTS.md konsistent geregelt: getrennte Varianten, eindeutige Namen, keine lokalen Kopien oder generische Basisklasse, interne Mutation, explizite Konfiguration, konkrete Keys/fachliche Verdrahtung lokal, technische Tests zentral und echte App-Key-Integration lokal.

Die überholte Formulierung zur erst nach der Auslagerung vorzunehmenden Materialanpassung wurde durch die dauerhaft gültige Regel ersetzt: Navigationsmaterialien referenzieren die implementierte Shared-Struktur und lokale App-Integration; weitergehende Konsolidierung erfolgt separat im freigegebenen Umfang. Keine temporären Aufgaben oder historischen Arbeitspaketdetails wurden als Architekturregel aufgenommen.

## Git-Abschluss und Freigabe

Die Abschlussprüfung umfasst git status, git diff --stat, git diff --check, git diff --name-only, neue Dateien und git log -1 sowie den Vergleich mit den vor Arbeitsbeginn gesicherten Datei-SHA-256.

Erlaubter Umfang: Shared-Navigation, Dokumentation der fünf Referenzanwendungen, TeachingMaterials und AGENTS.md. Keine Änderungen an Testquellen, fachlichen Kotlin-Dateien, Persistenz, Bildern, Effects, Scaffold-Konzepten, Bibliotheksversionen oder projektübergreifenden Build-/Testskripten. A5_13 und andere Lehrprojekte bleiben unverändert.

**Die Shared-Navigationsauslagerung ist abnahmefähig und wird zur Freigabe empfohlen.** Die bekannten historischen Testinstabilitäten bleiben für AP 8a sichtbar; neue Testfehler traten nicht auf. Kein Commit, Merge, Push oder Branchwechsel.
