# Prüfstand A5_10

## Aktuell: AP 11.9

Stand `6a7507e1`, ausgeführt am 16.12.2026. Die XML-Berichte weisen keine Fehler aus.

| Testsuite | Bestanden |
|---|---:|
| A5_10 Unit | 54 (16 Kurstests, 38 Validierungstests) |
| A5_10 Android | 9 (3 Kurstests, 6 Validierungstests) |

Danach hat AP 11.9k nur Kommentare und Dokumente geändert. Ein Vergleich der Kotlin-Tokens zeigt keine Abweichung. Build und Tests liefen nach AP 11.9k noch nicht erneut.

Von Hand geprüft mit laufender PeopleApi: erster Start mit leerem Server, Anlegen, Ändern nur des Namens, Bild ersetzen und entfernen, Löschen, gestoppte API mit Fehlermeldung und Wiederholung.

Der folgende Bericht beschreibt einen früheren Stand. Klassen, Tests und Abläufe daraus gibt es zum Teil nicht mehr.

# AP 6f.2b.1 – Implementierungs- und Prüfbericht

Historischer REST-Prüfbericht. Die hier genannten Laufzahlen und damals lokalen Navigationsnamen bleiben historische Angaben. Die aktuelle Shared-Navigation und ihre neuen Testläufe stehen in [AP 7b.4](../03_Navigation3/SharedNavigationValidation7b4.md).

## Ergebnis und Ausgangszustand

A5_10 ist auf zustandslose REST-Persistenz umgestellt. Der fachliche Bestand liegt auf dem Server; die angezeigte Liste liegt ausschließlich im PeopleUiState. ReadModel und Repository halten keinen Bestand. Die PeopleImagesAPI wurde nicht verändert.

Ausgangspunkt: Branch `develop/navigation3`, HEAD `0215d168`, sauberer Arbeitsbaum und laut Git synchron mit `origin/develop/navigation3`. Kein Branchwechsel, Commit, Merge oder Push. Version der Beispiele: AP 6f.2b.1, geprüfter uncommitteter Arbeitsstand auf dieser Basis.

## Abschließende Ergänzung: REST ohne künstliche Wartezeiten

Listenabruf, Detailabruf, Save und Delete enthalten keine künstlichen delayRead-/delayWrite-Wartezeiten mehr. Beide ViewModels verlieren AppTiming-Konstruktorparameter und Imports; Koin injiziert dort kein Timing mehr. Globals enthält keine Lese-/Schreibverzögerungen. AppTiming bleibt ausschließlich mit der unveränderten animationDuration erhalten.

Die neue zentrale AGENTS.md dokumentiert verbindlich Persistenz-, MVI-, Cancellation-, Navigations-, Kotlin- und Lehrmaterialregeln. Zulässiger Umfang der Ergänzung: A5_10_PeopleRetrofit, TeachingMaterials und ausschließlich diese neue AGENTS.md im Projektstamm. Keine anderen Lehrprojekte wurden verändert.

## Implementierung

- `PersonSnapShotStore.kt` und der ausschließlich dessen Implementierung prüfende Test `PersonSnapshotStoreTest.kt` entfallen vollständig.
- IPersonReadModel bietet ausschließlich `suspend selectListItems(): Result<List<PersonListItem>>`.
- PersonReadModel führt direkt einen getAll-Aufruf aus, sortiert die einzelne Antwort wie bisher ohne Beachtung der Großschreibung nach Nachname/Vorname und projiziert PersonDto direkt auf PersonListItem. Kein Flow, zusätzlicher IO-Dispatcher oder eigener CoroutineScope.
- PersonRepository verliert ausschließlich die Bestandsverwaltung. HTTP 404 als erfolgreiches null, JSON-/Multipart-Sequenz, serverseitige Bildlöschung, Remote-URL-Erhaltung, Statusprüfung, NetworkExceptionMapper und vorhandener NonCancellable-Rollback bleiben erhalten.
- PeopleViewModel besitzt keinen initialen Leseaufruf. Read und RetryLoad starten denselben One-Shot-Ablauf. Ein neuer Read cancelt seinen Vorgänger; ensureActive verhindert verspätete Zustandsänderungen. Ein vor dem Start zugeordneter LAZY-Job und invokeOnCompletion schützen den Loading-Zustand auch bei frühzeitigem Abbruch.
- PeopleAdapter sendet Read beim Eintritt in die aktive Destination und CancelRead beim Verlassen. DisposableEffect ist an ViewModel und isActiveDestination gebunden. Recomposition und verdeckte Composition starten keinen GET. Erfolgreicher Save und Cancel führen über das unveränderte fachliche Closing zurück; erst die tatsächliche Aktivierung startet den GET.
- Delete-Erfolg startet einen eigenständigen Read. Ein anschließender Ladefehler erhält die vorherigen listItems und steht in loadFailure; Retry wiederholt nur GET. Bestätigung und ursprünglicher Action-Kontext bleiben erhalten.
- Koin benötigt weder einen Store noch eine zusätzliche konkrete Repository-Bindung oder den bisherigen Projektionsdispatcher. Port-Bindings, Editor-Sessions und Bild-Use-Cases bleiben erhalten.
- Die sechs technischen Navigationsdateien sind durch echten Bytevergleich unverändert gegenüber HEAD und identisch mit A5_01. NavigationKeys und AppNavigation erhalten ausschließlich aktualisierte Kommentare; ihre Verdrahtung bleibt unverändert.
- PersonViewModel verliert ausschließlich die künstlichen REST-Verzögerungen und seine Timing-Abhängigkeit. Fachliches Closing, Guards und Bildverarbeitung bleiben erhalten. Detailadapter/-screen, Use Cases und Bildsession-Komponenten bleiben gegenüber HEAD unverändert. Kein Layoutumbau.

## Tests

PersonReadModelTest prüft einen GET je Aufruf, direkte Projektion, Sortierung, leere Listen, aktuellen Bestand bei wiederholtem Lesen, Netzwerk-/HTTP-Klassifikation und Cancellation.

PeopleViewModelLoadTest prüft Loading, Erfolg, leere Listen, Result- und geworfene Fehler, Erhaltung vorhandener Daten, Retry, alte Antworten und Fehler, Abbruch beim Verlassen sowie ViewModel-Clearing vor und nach Coroutine-Start. Kontrollierte Gates ersetzen zeitabhängiges Warten.

PeopleViewModelSwipeTest erhält Bestätigungs-, Fehler-, Cleanup- und Cancellation-Prüfziele. Hinzu kommt der getrennte Fall „Delete erfolgreich, GET fehlgeschlagen; Retry nur GET“. Alte emissionsbasierte Assertions werden durch explizite Request- und Zustandsprüfungen ersetzt.

AppNavigationTest verwendet weiterhin produktive NavigationState, Navigator und AppNavDisplay. Read-Zähler prüfen initialen Abruf, Save, Cancel, fehlgeschlagenen Save, Recomposition, verdeckte Liste sowie Predictive-Back-Abbruch und erfolgreichen Abschluss. Bestehende Snackbar-, IME-, FAB-, Closing-, Besuchsidentitäts- und Root-Assertions bleiben erhalten.

Repository-Bild- und Netzwerkvertragstests verlieren nur den entfernten Konstruktorparameter. DI-/Remote-Bildtests verwenden das vereinfachte appModule ohne Dispatcherargument. Flow-basierte Testfixtures in NetworkErrorPresentationTest dienen lediglich kontrollierten Testdaten; die produktive REST-Schnittstelle besitzt keine Flow-Kompatibilitätsschicht.

NavigationState-, Navigator-, Restoration- und AppNavDisplay-Tests bleiben unverändert.

PersonViewModelImageTest hält fehlgeschlagene und abgebrochene Save-Aufrufe jetzt mit CompletableDeferred offen. Die ursprünglichen Assertions für isSaving, Fehler und Cancellation bleiben erhalten. PersonViewModelCoordinationTest prüft Cancellation während des tatsächlichen Fake-Writes: ein gestarteter Versuch, kein erfolgreicher Abschluss, kein Session-Commit und kein Effect. Verspätete Load-Ergebnisse werden durch Gates statt delay(100) kontrolliert. Timing-Parameter entfallen außerdem aus Load-, Bestätigungs-, Netzwerk- und Gallery-Fixtures. Die Android-Konfiguration setzt nur die Animationsdauer.

## Vollständige Modulprüfungen

Alle Befehle wurden im MobileSystems-Hauptverzeichnis ausgeführt.

| Prüfung | Tool-Gesamtdauer | Gradle-Ausgabe | Tests | OK | Fehler | Skipped | Exit-Code | Ausführung |
|---|---:|---|---:|---:|---:|---:|---:|---|
| `./gradlew -p A5_10_PeopleRetrofit :assembleDebug` | 2,167 s | 2 s | – | – | – | – | 0 | finaler Build; 4 Tasks ausgeführt, 53 UP-TO-DATE |
| `./gradlew -p A5_10_PeopleRetrofit :testDebugUnitTest` | 9,530 s | 9 s | 148 | 148 | 0 | 0 | 0 | Testtask tatsächlich ausgeführt; 2 Tasks ausgeführt, 47 UP-TO-DATE |
| `./gradlew -p A5_10_PeopleRetrofit :connectedDebugAndroidTest` | 64,204 s | 1 min 3 s | 24 | 24 | 0 | 0 | 0 | tatsächlich auf Pixel_10 (Android 17/API 37) ausgeführt; 5 Tasks ausgeführt, 86 UP-TO-DATE |

Die Tool-Dauern stammen aus wallTimeMs der jeweiligen Shell-Sitzung, die danebenstehenden gerundeten Dauern direkt aus Gradle. Wiederverwendet wurde der Konfigurationscache, nicht das finale Testergebnis.

Testzahlen wurden aus den aktuellen, zugänglichen XML-Ergebnissen ermittelt:
- Unit: 24 aktuelle TEST-XML-Dateien, unter anderem Zeitstempel 2026-12-12T17:29:58.893Z, unter `A5_10_PeopleRetrofit/build/test-results/testDebugUnitTest/`.
- Android: aktuelles aggregiertes `TEST-Pixel_10(AVD) - 17.xml` unter `build/outputs/androidTest-results/connected/`, Zeitstempel 2026-12-12T17:30:11. Aggregierte Suite zählt 24 Tests; enthalten sind unter anderem der neue Recomposition-Test und Predictive Back.
- Buildberichte bleiben generierte, nicht versionierte Artefakte. Keine Testzahlen aus früheren Arbeitspaketen übernommen.

Frühere Vorläufe des Hauptarbeitspakets deckten veraltete DI-Testaufrufe und Imports auf; ein damaliger Android-Vorlauf fand kein verbundenes Gerät. Diese Probleme wurden vor der Ergänzung behoben. Die obige Tabelle ersetzt die früheren Abschlusszahlen vollständig.

Im ersten Unit-Lauf dieser Ergänzung (6,283 s, Exit 1; 148 Tests, 146 OK, 2 Fehler) erwarteten zwei Bild-ViewModel-Tests einen noch laufenden Save nach sofortigem Fake-Fehler. Ursache war ihre bisherige Abhängigkeit von der entfernten Demonstrationsverzögerung. Kontrollierte Request-Gates erhalten alle fachlichen Assertions. Der anschließende vollständige Unit-Lauf ist erfolgreich; keine Assertions wurden zur Herstellung eines Erfolgs abgeschwächt.

Kein offener Testfehler im endgültigen Stand. Der Unit-Lauf meldete mehrere Kotlin-Daemon-Sitzungen; die Testausführung war erfolgreich. Best-effort-Kompensation und teilweise erfolgreiche Bildoperationen bleiben die bekannten Themen für AP 6f.2c; HTTP-Anfragen bilden keine gemeinsame Transaktion.

## Tatsächliche Vereinfachungsbilanz

Gezählt wurden alle Kotlin-Dateien des Moduls: vorher aus dem vollständigen HEAD-Baum (einschließlich inzwischen gelöschter Dateien), nachher aus dem Arbeitsbaum. Zeilenzahlen enthalten Kommentare und Leerzeilen; sie sind keine reine Anweisungszahl.

| Bereich | Dateien vorher | Dateien nachher | Zeilen vorher | Zeilen nachher | Differenz |
|---|---:|---:|---:|---:|---:|
| Produktion, src/main | 51 | 50 | 4.115 | 3.718 | −397 |
| Unit-Tests einschließlich Fixtures | 32 | 31 | 3.895 | 3.847 | −48 |
| Android-Tests | 5 | 5 | 1.148 | 1.190 | +42 |

| Mechanismus | Vorher | Nachher |
|---|---|---|
| Fachlicher StateFlow im Data-Layer | ein Store-Bestand | keiner |
| Store-Datei | 88 Zeilen | entfernt |
| ReadModel | 192 Zeilen, Flow-Builder und Store-Beobachtung | 37 Zeilen, One-Shot |
| Repository | 251 Zeilen einschließlich Didaktik | 163 Zeilen einschließlich Didaktik |
| Koin-Appmodul | 193 Zeilen | 153 Zeilen |
| PeopleViewModel | 209 Zeilen, dauerhafter Collector | 170 Zeilen, einzelner Read-Job |
| Manuelle Listenoperationen | replace, upsert, remove, sortedByName im Store | entfernt; einfache Antwortsortierung im ReadModel |
| Snapshot-Abhängigkeiten | zwei Konstruktorabhängigkeiten und eine Store-Registrierung | entfernt |
| Zusätzliche konkrete Repository-Bindung | vorhanden | entfernt |
| ReadModel-Dispatcher | injiziert | entfernt |
| Mutex / Ladeversuchszähler | in A5_10 nicht vorhanden | nicht neu eingeführt |
| Aktivierung | kein expliziter REST-Read im Adapter | Read / CancelRead über DisposableEffect |
| Reaktiver UiState im ViewModel | vorhanden | erhalten |

Die Ergänzung allein reduziert die Produktion von 3.733 auf 3.718 Zeilen (−15). Unit-Tests steigen gegenüber dem ersten Abschluss von 3.837 auf 3.847 Zeilen (+10) durch die Gate-Prüfungen; Android-Tests sinken von 1.192 auf 1.190 Zeilen (−2). Entfernt wurden vier künstliche Warteaufrufe im Produktivcode, zwei ViewModel-Timing-Parameter, zwei DI-Argumente, zwei globale Verzögerungskonstanten und die beiden Verzögerungsfelder in AppTiming. Erhalten bleiben Animationsdauer und ihre DI-Registrierung.

Die zusätzlichen Markdown-Dateien sind Lehrmaterialien und kein Wachstum der Produktionsarchitektur. Ihre separat ermittelten Umfänge stehen am Ende dieses Berichts.

## Dauerhaft gesicherte Ergebnisse

- Vollständige tatsächliche Klassen in CodeExamples.md; pro Beispiel Projekt, relativer Pfad, Beschreibung, Lernziel, Basisstand und SHA-256.
- Acht Mermaid-Diagramme in Diagrams.md, ergänzende Navigations- und Vergleichsdiagramme.
- Deutsche Erläuterungen in Didactics.md und acht foliengeeignete Kernaussagen in Slides.md.
- SourceReferences.md mit Produktions- und Testquellen.
- SourceIndex.md mit 28 Themen der aktuellen und vorhergehenden Arbeitspakete; Erfasst bedeutet Quelleninventar, keine hier behauptete erneute Testausführung anderer Projekte.
- RoomVsRetrofit.md mit vollständigen gegenübergestellten Ports, ReadModels, Listen-ViewModels, Adaptern und Repositories aus A5_01 und A5_10.
- Beide Modul-READMEs erläutern die tatsächlich implementierte Architektur.
- README.md legt die verbindliche Pflege bei jedem weiteren Arbeitspaket fest; die neue zentrale AGENTS.md hält die Regeln projektweit fest.
- CodeExamples.md enthält jetzt auch die ausschließlich für Animationen verbleibende AppTiming-Klasse. Die 29 vollständigen Codekopien (19 Retrofit/Shared, 10 Vergleich) und sämtliche SHA-256 werden gegen den endgültigen Arbeitsstand geprüft.
- A5_01-Auszüge bleiben unverändert; ihre Demonstrationsverzögerungen sind ausdrücklich als außerhalb des geänderten REST-Projekts liegender Referenzstand erklärt.

AP 9a–9d konsolidieren Code, Diagramme, Didaktik/Folien und finale Versionszuordnung. Nach AP 7b müssen Navigation3/README.md, SourceIndex.md, SourceReferences.md, die Navigationsquellen in CodeExamples.md und die betroffenen Architekturdiagramme auf die endgültigen Shared-Pfade aktualisiert werden. Die endgültige Commit-Zuordnung bleibt bis zum freigegebenen Commit offen.

## Bewertung

A5_10 eignet sich als neue REST-Referenz: weniger fachliche Zustandsverwaltung, ein sichtbarer One-Shot-Vertrag und explizite Aktualisierung im UI-Ablauf. A5_13 kann diese Prinzipien übernehmen; seine relationalen Leseprojektionen gehören gemäß Folgearbeitspaketen auf den Server. Navigation bleibt davon unabhängig.

Die aktuellen Ergebnisse sind dauerhaft gesichert, aber bewusst als vorläufig dokumentiert gekennzeichnet. Die didaktische Konsolidierung aller anderen erfassten Themen bleibt AP 9 vorbehalten.

## Git-Abschluss und Dateiinventar

Branch und HEAD bleiben develop/navigation3 und 0215d168; laut Git synchron mit origin/develop/navigation3. Der Beginn dieser Ergänzung enthielt bereits den uncommitteten Stand von AP 6f.2b.1. Die nachfolgende Liste umfasst das vollständige Arbeitspaket gegenüber HEAD.

Geprüft werden git status, git diff --stat, git diff --check, git diff HEAD --check, git diff HEAD --name-only, git ls-files --others --exclude-standard und git log -1 --oneline. Die sechs technischen Navigationsdateien wurden zusätzlich bytegenau mit HEAD und A5_01 verglichen: alle unverändert und identisch.

### Moduldateien gegenüber HEAD

| Status | Relativer Pfad ab Repository-Wurzel |
|---|---|
| M | `A5_10_PeopleRetrofit/readme510.md` |
| M | `A5_10_PeopleRetrofit/readme510_ger.md` |
| M | `A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationTest.kt` |
| M | `A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/people/create_detail/GalleryImageIntegrationTest.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/AppTiming.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/Globals.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt` |
| D | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonSnapShotStore.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationKeys.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleIntent.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt` |
| M | `A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/data/readmodels/PersonReadModelTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryDeleteTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryImageTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/data/repositories/PersonRepositoryNetworkContractTest.kt` |
| D | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/data/repositories/PersonSnapshotStoreTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/NetworkErrorPresentationTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/navigation/NavigationEffectTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonDependencyInjectionTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelImageTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelRemoteImageTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/list/PeopleConfirmationStringTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/list/PeopleViewModelLoadTest.kt` |
| M | `A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/list/PeopleViewModelSwipeTest.kt` |

### Neue Dateien

- `AGENTS.md`
- `TeachingMaterials/01_MVI_StateFlow/README.md`
- `TeachingMaterials/03_Navigation3/README.md`
- `TeachingMaterials/05_Retrofit/CodeExamples.md`
- `TeachingMaterials/05_Retrofit/Diagrams.md`
- `TeachingMaterials/05_Retrofit/Didactics.md`
- `TeachingMaterials/05_Retrofit/README.md`
- `TeachingMaterials/05_Retrofit/Slides.md`
- `TeachingMaterials/05_Retrofit/SourceReferences.md`
- `TeachingMaterials/05_Retrofit/Validation.md`
- `TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md`
- `TeachingMaterials/README.md`
- `TeachingMaterials/SourceIndex.md`

30 bestehende Moduldateien geändert, 2 entfernt; 12 Markdown-Lehrmaterialien und die zentrale AGENTS.md neu. Die beiden Löschungen sind bereits im Index vorgemerkt. Kein Commit und kein Push.

Alle geänderten bzw. unversionierten Repository-Pfade liegen ausschließlich in A5_10_PeopleRetrofit, TeachingMaterials oder betreffen die neue AGENTS.md. Keine Änderungen an anderen Lehrprojekten, Shared, Servern, Gradle-Abhängigkeiten oder Build-/Testskripten. Die im IDE-Kontext erwähnten externen logs-Dateien wurden nicht bearbeitet.

Keine fachlichen StateFlows im Data-Layer; keine PersonSnapshotStore-Referenzen im Modul; keine delayRead-/delayWrite-Konstanten, Parameter oder Aufrufe im Kotlin-Produktions- und Testcode von A5_10. Ein vorhandener unbenutzter ObservationProbe-Testhelfer zur Flow-Cleanup-Simulation bleibt unverändert; er führt keine REST-Operationen aus.

Codekopien und SHA-256, relative Markdown-Links und Codeblock-Paare werden gegen den aktuellen Stand geprüft. git diff --check und git diff HEAD --check sind ohne Beanstandung.

### Separater Dokumentationsumfang

| Bereich | Vorher | Nachher |
|---|---:|---:|
| TeachingMaterials Markdown-Dateien | 0 | 12 |
| TeachingMaterials Zeilen einschließlich Codekopien | 0 | 3957 |
| Zentrale AGENTS.md | nicht vorhanden | 39 Zeilen |

Lehrmaterialien und Arbeitsregeln sind keine Erweiterung der produktiven REST-Architektur.
