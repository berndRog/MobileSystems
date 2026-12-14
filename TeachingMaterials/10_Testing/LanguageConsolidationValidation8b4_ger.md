# AP 8b.4 – Fachsprachliche Konsolidierung der PL-Referenzprojekte

## Ausgangsstand

`develop/teaching` und `origin/develop/teaching` standen beim Eintritt auf `af234d53`. Der technische Referenzstand `31869ef3` ist mit `teaching-baseline-2026-12-13` markiert. A5_10 und A5_11 waren gegenüber beiden Ständen unverändert. `git diff --check` war erfolgreich.

Der Arbeitsbaum enthielt bereits 58 geänderte Pfade in A5_01, 94 in A5_02 und zwei aktualisierte Lehrmaterialien aus AP 8b.3. Für AP 8b.3 lagen erfolgreiche Builds sowie 349 Unit-Tests und 48 Android-Tests vor. Der Abschlussbericht zu AP 8b.3 lag beim Eintritt noch nicht vor. Die Room-Dateien dienten als Vergleichsgrundlage und wurden in AP 8b.4 nicht bearbeitet. Shared aus AP 8b.1 und AP 8b.2 lag bereits in `af234d53` vor.

Maßgeblich waren AGENTS.md, das technische Glossar, die Shared-Navigationsarchitektur und die Retrofit-Unterlagen. [Glossar](../00_Architecture/TechnicalGlossary_ger.md) · [Navigation 3](../03_Navigation3/SharedNavigationDesign.md) · [REST-Architektur](../05_Retrofit/Didactics.md)

## Umfang und Qualitätsprüfung

| Projekt | Kotlin-Dateien geprüft / geändert | Kommentartokens | Übersetzt | Deutsch präzisiert | KDocs geprüft / übersetzt | Technische Tokens unverändert | XML-Dateien / Kommentare |
|---|---:|---:|---:|---:|---:|---:|---:|
| A5_10_PeopleRetrofit | 76 / 54 | 383 | 242 | 5 | 23 / 23 | 100 | 9 / 0 |
| A5_11_NewsApiRetrofit | 62 / 32 | 138 | 74 | 10 | 4 / 4 | 28 | 9 / 0 |

Der erste Durchgang erfasste die vorhandenen Kommentare und formulierte die englischen Erläuterungen aus dem fachlichen Kontext neu. Der zweite Durchgang glich die bearbeiteten Stellen mit den Implementierungen und vergleichbaren Komponenten ab. Er präzisierte unter anderem die Grenzen von JSON-Update und Bild-Upload, die Visit- und Owner-Guards sowie die Unterscheidung zwischen Room-Beobachtung und explizitem REST-Abruf. In A5_11 beschreibt der Kommentar bei Search die tatsächliche Coroutine-Lebensdauer. Ein weiterer Search-Intent bricht den laufenden Request nicht ab.

Der Sprachabgleich umfasst den gesamten Kommentarbestand. Eine lückenlose zweite Lektüre jeder vollständigen Kotlin-Datei ist nicht separat nachgewiesen. Die technische Prüfung umfasst dagegen nachweislich alle 138 Dateien.

Die technischen Ausnahmen umfassen auskommentierten Kotlin-Code und die zugehörigen Fragmente in `Type.kt`, `Globals.kt`, den News-DTOs und den News-Netzwerktests. Dazu zählen leere Trennkommentare, Typnotizen und der technische Bezeichner `ConnectionPolicy.NONE`. Die englische Zeile im auskommentierten Material-Typografiebeispiel bleibt Teil dieses unveränderten Beispiels. Der englische Linktext im KDoc zu `ExampleInstrumentedTest` bleibt als vorhandene technische Referenz erhalten. `Internet` ist eine deutschsprachig gebräuchliche Abschnittsbezeichnung.

## Vorher und nachher

| Projekt und Quelle | Vorher | Nachher | Fachlicher Schwerpunkt |
|---|---|---|---|
| A5_10 [PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) | Preserve the previous case-insensitive last-name/first-name list order. | Die Liste ist nach Nachname und Vorname sortiert. Groß- und Kleinschreibung bleiben unberücksichtigt. | Sortierung der einzelnen Response |
| A5_10 [IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt) | DELETE has no Person response body. Response<Unit> keeps the HTTP status | DELETE liefert keine Person im Response-Body. | Statusprüfung über Response<Unit> |
| A5_10 [PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | HTTP 404 represents the valid result | HTTP 404 bedeutet, dass es zur ID keinen Datensatz gibt. | HTTP 404 als gültiges null-Ergebnis |
| A5_10 [PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | This is a best-effort compensation. Cancellation or a | NonCancellable ermöglicht den Löschversuch auch nach einem Coroutine-Abbruch. | Best-Effort-Kompensation mit NonCancellable |
| A5_10 [appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt) | Its storage wrapper ignores remote URLs during replace, commit and discard. | Der umschließende Dateispeicher überspringt lokale Löschversuche für HTTP(S)-URLs. | Lokale Dateiverwaltung und entfernte Referenzen |
| A5_10 [PersonListItem.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/PersonListItem.kt) | Immutable-by-convention display projection, including the already assembled name.<br>The id connects row actions to domain operations; this is not an editable form. | Enthält Anzeigewerte der Personenliste einschließlich des zusammengesetzten Namens.<br>Die ID ordnet Listenaktionen dem betreffenden Datensatz zu. | Listenprojektion und Identität |
| A5_10 [IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt) | Domain port for loading one person and writing validated snapshots.<br>Success with null from findById means absence; other failures use Result.<br>Implementations propagate cancellation. Reactive list reads use IPersonReadModel.<br>remove deletes the server record; the use case coordinates local file cleanup. | Definiert das Laden einer Person und fachliche Schreiboperationen.<br>Result.success(null) aus findById bedeutet, dass es zur ID keinen Datensatz gibt.<br>Fehler werden als Result gemeldet. Cancellation wird weitergegeben. IPersonReadModel führt Listenabrufe aus.<br>remove löscht die Person auf dem Server. Der Use Case koordiniert eine mögliche lokale Bildbereinigung. | Einzelabruf, Schreiben und One-Shot-Liste |
| A5_10 [AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | Resolve the editor inside its entry-specific ViewModelStore. | Jeder Editor-Visit erhält sein ViewModel aus dem ViewModelStore seines Entry. | ViewModelStore für einen konkreten Visit |
| A5_10 [PersonValidator.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonValidator.kt) | Ignore leading and trailing whitespace during validation. | Leerzeichen an den Rändern zählen bei der Prüfung nicht mit. | Validierung eines lokalen Werts |
| A5_10 [PersonViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) | Enter try/finally immediately, even if the scope is cancelled before dispatch. | UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag auch bei Abbruch zurücksetzt. | Aufräumen des Busy-Zustands bei Abbruch |
| A5_10 [PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | Also runs when cancellation happens before the coroutine starts. | Der Abschluss-Callback läuft auch bei Abbruch vor dem Coroutine-Start. | Job-Abschluss vor Coroutine-Start |
| A5_10 [PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | A GET failure is handled independently and must not become a delete failure. | Nach erfolgreichem DELETE startet ein eigener GET. Ein Fehler dabei ist ein Ladefehler. | Getrennte Ergebnisse von DELETE und GET |
| A5_10 [PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) | Only committed destination activation starts a request, never recomposition. | Die aktive Liste sendet Read. Beim Verlassen oder Entfernen aus der Composition sendet sie CancelRead. | Read bei Aktivierung, CancelRead beim Verlassen |
| A5_10 [PersonViewModelCoordinationTest.kt](../../A5_10_PeopleRetrofit/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModelCoordinationTest.kt) | Suspend the actual write; no demonstration delay is needed. | Das Gate hält den Schreibvorgang bis zur Freigabe durch den Test an. | Kontrollierter Schreibvorgang im Test |
| A5_11 [NewsApiLiveIntegrationTest.kt](../../A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/data/remote/NewsApiLiveIntegrationTest.kt) | A configured but rejected key is a missing prerequisite, not a passing request. | Lehnt die API den konfigurierten Schlüssel ab, fehlt eine Voraussetzung für diesen Live-Test. | Voraussetzung für Live-Tests |
| A5_11 [IArticleDao.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/local/IArticleDao.kt) | Room reruns the query whenever the Article table changes. | Solange der Flow gesammelt wird, führt Room die Abfrage nach relevanten Tabellenänderungen erneut aus. | Room führt die beobachtete Abfrage erneut aus |
| A5_11 [NewsReadModel.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/NewsReadModel.kt) | Read-only REST access; Article already supplies the fields required by the UI. */ | Führt einen One-Shot Read für die NewsAPI-Suche aus. Article enthält die benötigten Anzeigewerte. | One-Shot Read der NewsAPI |
| A5_11 [NewsReadModel.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/NewsReadModel.kt) | A successful HTTP status can still contain an API error. | Auch eine erfolgreiche HTTP-Response kann status=error enthalten. | API-Fehler trotz erfolgreichem HTTP-Status |
| A5_11 [NavigationKeys.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationKeys.kt) | One visit is one entry, even when the same article is opened again. | entryId unterscheidet Visits desselben Artikels und bleibt bei State Restoration erhalten. | Visit-Identität bei Wiederherstellung |
| A5_11 [AppNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | Bind each provider to its stack owner, including hidden stacks. | Der EntryProvider bindet jeden Entry an den Owner seines Backstacks. | Owner-Zuordnung für jeden Entry |
| A5_11 [NewsNetworkIntegrationTest.kt](../../A5_11_NewsApiRetrofit/src/test/java/de/rogallab/mobile/data/remote/NewsNetworkIntegrationTest.kt) | This test-only client copy exercises Retrofit and logging without opening a socket. | Die Client-Kopie prüft Retrofit und Logging ohne Netzwerkverbindung. | Retrofit-Integration ohne Socket |

## Konsistenz zwischen den Projekten

| Konzept | Vergleich | Gemeinsame Formulierung |
|---|---|---|
| Listenprojektion | A5_01 und A5_10, PersonListItem | Enthält Anzeigewerte der Personenliste einschließlich des zusammengesetzten Namens. |
| Snackbar und Navigation | A5_01 und A5_10, PersonEffect und PeopleEffect | Einmalige UI-Anforderungen, die der Adapter sammelt und an den Host weitergibt. |
| Gültigkeit optionaler Eingaben | A5_01, A5_02 und A5_10, PersonValidator | Ein leerer Wert ist für dieses optionale Feld gültig. |
| DI und Editor-Session | A5_01 und A5_10, appModules | Das Delegate und die beiden Use Cases zum Speichern verwenden dieselbe Instanz. |
| Rücknavigation und Snackbar | A5_01 und A5_10, AppNavigation | Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste und Editor erhalten. |
| Owner | A5_02 und A5_11, AppNavigation | Der EntryProvider bindet jeden Entry an den Owner seines Backstacks. |
| Top-Level-Konfiguration | A5_02 und A5_11, NavigationKeys | Die Reihenfolge bestimmt die BottomNavigation. Der erste Key ist die Startdestination. |
| REST und Room | A5_10 PersonReadModel, A5_11 NewsReadModel, A5_01 PersonReadModel und A5_11 IArticleDao | REST liefert pro Aufruf ein Result. Room führt eine gesammelte Abfrage nach relevanten Tabellenänderungen erneut aus. |

## Technischer Nachweis und Quellkopien

Der Kotlin-Lexer aus dem Compiler 2.4.21 verglich alle Dateien mit dem beim Eintritt gesicherten Quelltext. Dieser war für beide Projekte bytegleich mit `31869ef3`. In A5_10 stimmen 64.566 und in A5_11 34.209 Nicht-Kommentar-Tokens einschließlich Whitespace exakt überein. Die Prüfung umfasst Typ, Text und Reihenfolge der Tokens. Die Kommentartokens stehen in denselben Tokensequenzen und behalten ihre Zeilenumbrüche, Typen und Anzahl. Bestehende KDoc-Tags und Links wurden verglichen. Die XML-Dokumente wurden mit Expat gelesen und sind bytegleich zum Eintrittsstand. In den je neun XML-Dateien gibt es keine Kommentartokens.

25 vollständige Quellkopien wurden mit den tatsächlichen Quellen abgeglichen. Die folgende Tabelle enthält die 22 aktualisierten Kopien einschließlich der mehrfach verwendeten Beispiele. AGENTS.md und das Glossar erforderten keine Änderung.

| Lehrmaterial | Quelldatei | SHA-256 |
|---|---|---|
| [SharedNavigationCodeExamples.md](../../TeachingMaterials/03_Navigation3/SharedNavigationCodeExamples.md) | [A5_10 AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | `04f695911e4f00263f8ce30f04c6fdfda839e37c88c40e24f3ea53ee9c089b34` |
| [SharedNavigationCodeExamples.md](../../TeachingMaterials/03_Navigation3/SharedNavigationCodeExamples.md) | [A5_11 AppNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | `7c7676a54c1b3c20d3e71f9fc9beb4909c2e17273db471a2b6161b053ea254a3` |
| [SharedNavigationCodeExamples.md](../../TeachingMaterials/03_Navigation3/SharedNavigationCodeExamples.md) | [A5_10 NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt) | `dcffaed45896c4bb84258e7955b092b43b1a3f874767bba2d9b1184f1bf348ea` |
| [SharedNavigationCodeExamples.md](../../TeachingMaterials/03_Navigation3/SharedNavigationCodeExamples.md) | [A5_11 NavigationRestorationTest.kt](../../A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt) | `8f19aa0f626985df975a48a06a21af43bc3b47cd81eeaa97717f0ee527ab50a4` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 IPersonWebservice.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/IPersonWebservice.kt) | `b9b1935618e3bb0e94aefd0ce112597d8fbdf9725364ff44658710b0a80ec611` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PersonDto.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/remote/dtos/PersonDto.kt) | `d8027bdc446d15be766112203b637b3b705d6a23294d14674e353e2ab1e8d130` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 IPersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt) | `f3af172c0a3b867e305a2d116e1c309d27968b188705fed3cedcf1983148ead4` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | `7015eec8f03587ad3af9e712c3da53f8ab076f96336ef881c672ecd28f563500` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) | `36d794a1f90c36bf813ce60ad3d7f93a295ac134a4564426cf02b051cf971a77` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 mappings.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/mapping/mappings.kt) | `28ea36a1504377c1df669a8f61f949b5b3b5d6eba3ca9547c40e4244f5ca7d23` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PeopleUiState.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleUiState.kt) | `9ab88d10fc55bcd23ea7556c06f6e8e50f34bb867cd0f9a64b6f1f3d77ef61c8` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | `168519f500a3c035b3b980d3fac3ff5b99652c699f363615599e1f56d5208444` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) | `c4cdceab2687e6a63e27ad75698eff38f64e4d78cefda08474d0b5a66dc87eca` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 appModules.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/di/appModules.kt) | `a4905f162c69943514270b4efc8043cc5fea587fb7a3b27d1d2c69db82c3839d` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PersonViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) | `dec6c982d7a8b6ba49edc4abdcd92f7dcc53502266890c66c1c059a086822bc3` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 PersonAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) | `89f378466476dac64f8ebb2422a56fea81914f8403cebbdfbbdfae714c068c95` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) | `04f695911e4f00263f8ce30f04c6fdfda839e37c88c40e24f3ea53ee9c089b34` |
| [CodeExamples.md](../../TeachingMaterials/05_Retrofit/CodeExamples.md) | [A5_10 AppTiming.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/AppTiming.kt) | `d0deadcb23d7c61dc4bd4928bbe5af435c6afafb1bbe43cd59aedf2b750a8ade` |
| [RoomVsRetrofit.md](../../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md) | [A5_10 PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) | `36d794a1f90c36bf813ce60ad3d7f93a295ac134a4564426cf02b051cf971a77` |
| [RoomVsRetrofit.md](../../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md) | [A5_10 PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | `168519f500a3c035b3b980d3fac3ff5b99652c699f363615599e1f56d5208444` |
| [RoomVsRetrofit.md](../../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md) | [A5_10 PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) | `c4cdceab2687e6a63e27ad75698eff38f64e4d78cefda08474d0b5a66dc87eca` |
| [RoomVsRetrofit.md](../../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md) | [A5_10 PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | `7015eec8f03587ad3af9e712c3da53f8ab076f96336ef881c672ecd28f563500` |

## Build und Tests

Die Testläufe verwendeten den vorhandenen Pixel_10. Die Test-Tasks wurden mit `--rerun` ausgeführt. Die Testzahlen stammen aus frisch geschriebenen JUnit-XML-Dateien. Die letzten Präzisierungen an deutschen Kommentarblöcken wurden anschließend erneut mit dem Lexer verifiziert.

| Befehl | Exit-Code | Dauer in s | Bestanden | Fehler | Skips | XML-Dateien |
|---|---:|---:|---:|---:|---:|---:|
| `./gradlew -p A5_10_PeopleRetrofit :assembleDebug --console=plain` | 0 | 5.190 | – | 0 | 0 | 0 |
| `./gradlew -p A5_10_PeopleRetrofit :testDebugUnitTest --rerun --console=plain` | 0 | 6.173 | 132 | 0 | 0 | 21 |
| `./gradlew -p A5_10_PeopleRetrofit :connectedDebugAndroidTest --rerun --console=plain` | 0 | 61.116 | 22 | 0 | 0 | 1 |
| `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug --console=plain` | 0 | 4.367 | – | 0 | 0 | 0 |
| `./gradlew -p A5_11_NewsApiRetrofit :testDebugUnitTest --rerun --console=plain` | 0 | 4.738 | 57 | 0 | 0 | 11 |
| `./gradlew -p A5_11_NewsApiRetrofit :connectedDebugAndroidTest --rerun --console=plain` | 0 | 58.636 | 17 | 0 | 2 | 1 |

Die zwei Debug-Builds waren erfolgreich. Von 189 Unit- und 41 Android-Testfällen bestanden 189 beziehungsweise 39. Ausschließlich die beiden optionalen Methoden in `NewsApiLiveIntegrationTest` wurden wegen des fehlenden Opt-in übersprungen. Laufzeit der sechs Aufgaben insgesamt rund 140 Sekunden.

## Freigabe

Die technischen Kriterien für die Freigabe als PL-Referenzprojekte sind erfüllt. Die fachsprachliche Abnahme sollte den offenen Nachweis zur vollständigen zweiten Kontextlektüre berücksichtigen. Der Codezustand und das Laufverhalten erlauben eine fachliche Prüfung der Kommentare ohne erneute Implementierungsarbeit.

Die Git-Abschlussprüfung umfasst Status, Stat, Diff-Check, Pfadliste und die letzten drei Commits. Shared, die übrigen Lehrprojekte und historische Prüfberichte blieben gegenüber dem Eintrittsstand unverändert. Die vorbestehenden Änderungen aus AP 8b.3 wurden erhalten.
