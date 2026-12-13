# AP 7b.3 – Multiple-Backstack-Navigation in Shared

Stand: 13.12.2026. Geprüfter Arbeitsstand auf Basis von `b04994fe`, Branch `develop/navigation3`; kein neuer Commit.

Historischer Prüfbericht AP 7b.3. Tabellen, Laufzeiten, Skips und die beiden fehlgeschlagenen A5_02-Vorläufe bleiben unverändert. Die aktuelle Abschlussprüfung steht in [AP 7b.4](SharedNavigationValidation7b4.md).

## Ergebnis und Ausgangszustand

Der Arbeitsbaum war zu Beginn sauber. HEAD und origin/develop/navigation3 standen auf b04994fe; AP 7b.2 war committed. AGENTS.md und die freigegebenen Entwurfs-/Implementierungsunterlagen wurden gelesen. Eine erneute Architekturanalyse wurde nicht durchgeführt.

Die sieben Multiple-Komponenten sind nach dem freigegebenen Entwurf implementiert. A5_02, A5_11 und A5_12 verwenden direkt Shared und behalten lokal ausschließlich NavigationKeys.kt und comp/AppNavigation.kt. Die produktive Shared-Single-Variante und ihre Tests bleiben unverändert.

Alle abschließenden Build-, Unit- und Android-Prüfungen sind erfolgreich. Zwei vorherige A5_02-Gerätefehler desselben unveränderten Save-/IME-Tests werden unten ausdrücklich dokumentiert. Live-NewsAPI-Tests behalten ihre Opt-in-Voraussetzungen.

## Komponenten und öffentliche Schnittstellen

Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/`.

| Datei | Öffentliche Schnittstelle / Aufgabe |
|---|---|
| MultiNavigationState.kt | rememberMultiNavigationState(topLevelKeys); topLevelKeys, selectedTopLevel, startTopLevel, stackFor(key), backStack, isActive(owner, key), lesender popReason |
| MultiNavigator.kt | selectTab(key), navigateTo(owner, from, destination), navigateBack(owner, from, reason), onSystemBack(), logStacks(operation) |
| MultiNavDisplay.kt | navState, onSystemBack, animationDuration, modifier, entryProviderFor |
| NavigationEntries.kt | MultiNavigationState.toDecoratedEntries(entryProviderFor) |
| RememberNavKey.kt | rememberNavKey(initialKey, topLevelKeys), konfigurationsgebundener interner Serializer |
| TopLevelKey.kt | Offener NavKey-Vertrag mit icon und labelRes |
| AppBottomNavigation.kt | topLevelKeys, selectedTopLevel, onTopLevelSelected; zustandslose Material-3-Darstellung |

Die bestehenden Shared-Helfer add, remove und logNavigationOperation bleiben internal. Auch State-Konstruktor, mutable Backstacks, Auswahlzustand und PopReason-Setter bleiben intern. Keine öffentliche Mutationsschnittstelle für App-Tests; keine Aliases, Wrapper, generische Basisklasse oder REST-/Paging-Abhängigkeit.

Die sieben Kotlin-Entwürfe konnten ohne Änderungen an ihren Navigationsalgorithmen oder Bibliotheksverträgen übernommen werden. NavDisplay, LocalActivity, Decorators und Transitionen verwenden die bereits vorhandenen Versionen.

## Navigation und Lebensdauer

- Statische geordnete TopLevelKeys, erster Key als Startdestination; leere, doppelte und nachträglich veränderte Konfiguration werden abgewiesen.
- Stabile reaktive, öffentlich unveränderbare Stack-Ansichten; auch die Konfiguration ist eine unveränderbare Kopie.
- Owner und vollständiger Visit-Key werden beim Callback-Aufruf geprüft. Verdeckte, entfernte, fremde und alte Visits können keine Historie verändern.
- Abgewiesene fachliche Pops verändern den PopReason nicht. Tabwechsel und Reselect erhalten sämtliche Historien.
- Multi-System-Back setzt wie bisher CANCEL, poppt zuerst im ausgewählten Stack, kehrt an einer anderen Tab-Wurzel zum erhaltenen Start-Stack zurück und liefert erst an dessen Root false. Die abweichende Single-Regel bleibt unverändert.
- Jeder Backstack behält dauerhaft eigene SaveableStateHolder-/ViewModelStore-Decorators, auch wenn er unsichtbar ist. Der gesamte Start-Stack bildet das Präfix vor einem anderen ausgewählten Stack.
- Verdeckte Entries behalten Form-, Scroll- und ViewModel-Zustände. Erst Pop gibt Stores frei; neue Visits erhalten neue Stores. ViewModelStores werden nicht zwischen Ownern vermischt.
- Display und BottomNavigation kennen keine fachlichen ViewModels. AppNavigation hält Listen-ViewModels oberhalb der Entries und löst Detail-ViewModels innerhalb der dekorierten Entries auf.

## Integration und entfernte Kopien

In dieser Reihenfolge migriert: A5_02 als Drei-Stack-Referenz, A5_11 als Zwei-Stack-Referenz, A5_12 als Paging-Variante.

Je Anwendung entfernt: NavigationState.kt, Navigator.kt, comp/AppNavDisplay.kt, BackStackOperations.kt, NavigationEntries.kt, RememberNavKey.kt, TopLevelKey.kt und comp/AppBottomNavigation.kt. Damit entfallen die letzten drei lokalen BackStackOperations-Kopien.

AppNavigation erhält explizite TopLevel-Konfiguration und Animationsdauer. Koin-AppTiming-Auflösung bleibt im Anwendungsmodul. NavigationKeys ändern ausschließlich ihren technischen TopLevelKey-Import; konkrete Klassen, Serializable-Annotationen, Resource-Getter, Reihenfolge, Geschäftsparameter und entryIds bleiben erhalten.

Die sieben betroffenen Listenadapter ändern ausschließlich Imports und den topLevelKeys-Parameter beim BottomNavigation-Aufruf. Ein normalisierter Dateivergleich bestätigt unveränderte Adapter-Bodies abgesehen von diesem Konfigurationsargument. Screens, fachliche ViewModels, Persistenz, Bildverarbeitung, Effects, Scaffolds, FAB, IME und Insets wurden nicht umgebaut.

A5_02 behält Person → Car im ursprünglichen People-Stack und Back zur unveränderten Person. A5_11/A5_12 behalten News/Articles, ArticleKey/allowSave und Save ohne erzwungenen Pop. Snackbar-Actions behalten die ursprüngliche Entitäts-/Artikelidentität.

## Serialisierung und Restoration über Modulgrenzen

TopLevelKey ist offen, weil konkrete Serializable-Keys in anderen Modulen implementiert werden. rememberSerializable verwendet einen konfigurationsgebundenen TopLevelKeyStateSerializer, der an Android NavKeySerializer delegiert. Keine allgemeine polymorphe Registry, eigene Reflection oder numerische Tab-Indizes.

Shared prüft das tatsächliche Saved-State-/JSON-Format, alle drei technischen Root-Keys, Detail-Key-Fallback, lesbare unkonfigurierte Root-Keys und beschädigte Daten. Zusätzlich werden zwei und drei vollständige Historien mit Visit-Identität, Owner-Guards und Auswahl wiederhergestellt.

Jede Anwendung besitzt nun `src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt` mit der öffentlichen Shared-Factory und MultiNavigator:

| Anwendung | Tatsächlich ausgeführte Restoration-Fälle |
|---|---|
| A5_02 | Drei Auswahl-Restores sowie alle drei Historien einschließlich Person → Car im People-Stack; vier Fälle |
| A5_11 | News-/Articles-Auswahl und beide vollständigen Historien mit ArticleKey, allowSave, Visit-Identität und Guards; drei Fälle |
| A5_12 | Dieselben drei Fälle mit den eigenen tatsächlichen App-Key-Klassen |

Die bisherigen direkten Zugriffe von App-Key-Tests auf den internen Auswahl-Serializer verwenden jetzt den öffentlichen Navigation-3-NavKeySerializer. Der Shared-Wrapper selbst wird zentral getestet; seine tatsächliche Verdrahtung über die Modulgrenze wird durch die Factory-Restoration in jedem App-Test-APK geprüft.

Dies ist Saveable-State-Restore, kein vollständiger Process-Death-Nachweis. Wiederhergestellte Backstacks persistieren nicht automatisch im Speicher gehaltene Paging-Seiten.

## Zentralisierte Tests und erhaltene fachliche Prüfziele

| Shared-Testklasse | Quelle / erhaltene Prüfziele |
|---|---|
| MultiNavigationStateTest | Alle neun vorher in den drei Apps byteidentischen Zustandsfälle; zusätzlich unveränderbare Konfigurationskopie und unabhängige Zwei-Stack-Konfiguration |
| MultiNavigatorTest | Alle 18 vorher byteidentischen Operationsfälle: Owner/Visit, verspätete Callbacks, Root, SAVE/CANCEL, System Back, Reselect und Logging |
| RememberNavKeyTest | Saved-State-/JSON-Roundtrip, Auswahl-Restoration, Fallback; zusätzlich unkonfigurierter Root, beschädigte Daten und drei ungültige Konfigurationen |
| TopLevelKeyTest | Technischer Icon-/Label-Vertrag und Root-/Stack-Zuordnung |
| NavigationEntriesTest | Vereinigungsmenge aller fünf vorhandenen Decorator-/Owner-/Scroll-/Store-Fälle einschließlich dritter unsichtbarer Historie |
| AppBottomNavigationTest | Alle drei vorhandenen stateless Fälle; zusätzlich sichtbare konfigurierte Reihenfolge und Reselect-Callback |
| MultiNavigationRestorationTest | Tatsächlicher Factory-Restore mit zwei und drei vollständigen Historien |
| MultiNavDisplayTest | Produktives Display mit System Back über eine Tabgrenze zum erhaltenen Start-Detail und anschließendem Pop |

Insgesamt 41 Multiple-Unit-Tests und zwölf Multiple-Android-Tests in Shared. Gemeinsamer BackStackOperationsTest und sämtliche Single-Tests bleiben unverändert erhalten. Technische Serializable-TestKeys liegen in getrennten Unit-/Android-Source-Sets; Shared kennt keine konkreten App-Keys.

App-spezifische Icon-/Label-Assertions bleiben zusätzlich in den NavigationKeysTests. Die A5_02-NavigationPathsTest-Klasse wurde mit unveränderten fachlichen Assertion-Zielen von Unit nach Android verschoben, damit sie die öffentliche composable Factory statt interner Konstruktoren verwenden kann. Vier Pfadfälle sind auf dem AVD erfolgreich ausgeführt.

AppNavigation-/AppNavigationLayout-, Save-/Cancel-, Effect-, Snackbar-/Action-, IME-/FAB-, Gesten- und Paging-Tests bleiben in ihren Anwendungen. Es wurden keine fachlichen Assertions abgeschwächt.

## Paging-Nachweis

Data-/Domain-Layer, NewsReadModel, PagingSource, Pager/PagingConfig, cachedIn, fachliche ViewModels, LoadState-/Retry-/Refresh-Verarbeitung und Item-Keys bleiben unverändert.

Der A5_12-Unit-Harness verwendet weiterhin tatsächliche ViewModels, ReadModel, Pager/PagingSource und kontrollierte Webservice-Requests. Seine ursprüngliche AppTiming-Animationsdauer von 160 ms wird nun explizit aus Koin an MultiNavDisplay übergeben; sie wurde nicht zur Vereinfachung des Tests verkürzt.

Erfolgreich geprüft:

- `loadedPagesAndScrollPositionSurviveArticleAndTabChanges_withoutNewRequests` auf JVM und Gerät: spätere Listeneinträge und deren Position bleiben nach Detail-/Tabwechseln erhalten; Request-Liste bleibt exakt gleich; pagerStarts bleibt 1.
- `bothOpenArticleStacksRetainTheirVisitsAndModels_withoutRestartingPaging` auf JVM: unabhängige Entry-ViewModels und Visit-IDs beider Historien, Store-Freigabe nach Pop, frische Instanz bei neuem Besuch, unveränderte Requests, je ein Listen-ViewModel und pagerStarts = 1.
- Initialer Paging-Fehler, Retry und erneutes Absenden derselben Suche bleiben auf dem Gerät erfolgreich.

Keine zweite Collection, kein zusätzlicher Pager oder SnapshotStore wurde eingeführt.

## Aktuelle Modulprüfungen

Vorhandener AVD: Pixel_10, Android 17. Alle verbundenen Tests wurden tatsächlich ausgeführt. Die Unit-Test-Tasks wurden ebenfalls ausgeführt; andere Build-Tasks waren teilweise UP-TO-DATE. Keine Testzahlen aus AP 7b.2 übernommen.

| Modul / abschließender Befehl | Dauer | Unit: Tests/OK/Fehler/Skipped | Android: Tests/OK/Fehler/Skipped | Exit |
|---|---:|---|---|---:|
| Shared: `./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug :Shared:testDebugUnitTest :Shared:connectedDebugAndroidTest` | 55,711 s | 203 / 203 / 0 / 0 | 55 / 55 / 0 / 0 | 0 |
| A5_02: `./gradlew -p A5_02_UsedCarsRoom3 :assembleDebug :testDebugUnitTest :connectedDebugAndroidTest` | 104,115 s | 237 / 237 / 0 / 0 | 28 / 28 / 0 / 0 | 0 |
| A5_11: `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest` | 10,614 s | 57 / 57 / 0 / 0 | – | 0 |
| A5_11: `./gradlew -p A5_11_NewsApiRetrofit :connectedDebugAndroidTest` | 64,951 s | – | 19 / 17 / 0 / 2 | 0 |
| A5_12: `./gradlew -p A5_12_NewsApiPagingRetrofit :assembleDebug :testDebugUnitTest :connectedDebugAndroidTest` | 67,678 s | 80 / 80 / 0 / 0 | 21 / 19 / 0 / 2 | 0 |
| Abschließender Gesamtstand, keine Doppelzählung früherer Läufe | | 577 / 577 / 0 / 0 | 123 / 119 / 0 / 4 | |

Dauer bezeichnet die gemessene Prozesslaufzeit des jeweiligen gruppierten Befehls. Eine gemeinsame Laufzeit wird nicht als separat gemessene Dauer einzelner Tasks ausgegeben. Zahlen stammen aus den aktuellen JUnit-XML-Ergebnissen.

Die jeweils zwei übersprungenen Android-Tests von A5_11/A5_12 sind die vorhandenen NewsApiLiveIntegrationTests. Begründung: `Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.` Kein Opt-in, API-Vertrag oder Internet-Prerequisite wurde geändert.

### Vorherige Läufe und offener Instabilitätsbefund

Der erste Compile-Lauf meldete einen fehlenden öffentlichen Factory-Import im A5_02-Pfadtest und verbliebene direkte App-Zugriffe auf den alten Auswahl-Serializer. Diese migrationsbedingten Testanpassungen wurden korrigiert, ohne Shared-internal APIs zu öffnen. Anschließende Build-/Unit-Läufe waren erfolgreich.

A5_02 `AppNavigationLayoutTest.allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar` zeigte zwei unterschiedliche Fehler:

| Lauf | Dauer | Tests/OK/Fehler/Skipped | Befund | Exit |
|---|---:|---|---|---:|
| Erster vollständiger Gerätelauf | 90,308 s | 28 / 27 / 1 / 0 | Save-Komponente nach performScrollTo nicht angezeigt; clickSave Zeile 578 | 1 |
| Isolierter Diagnoselauf desselben Tests | 22,385 s | 1 / 0 / 1 / 0 | Erwartete Nachricht „Test Person wurde gespeichert.“ fehlte; awaitText nach Save | 1 |
| Abschließender vollständiger Lauf ohne Test-/Layoutänderung | 104,115 s | 28 / 28 / 0 / 0 | Derselbe Test und alle übrigen Fälle erfolgreich | 0 |

Isolierter Aufruf: `./gradlew -p A5_02_UsedCarsRoom3 :connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest#allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar`.

Die Layout-Testdatei, ihre Assertions/Timeouts sowie Screens und Scaffolds sind gegenüber dem Ausgang unverändert. Damit ist Instabilität dieses Prüfablaufs beobachtet; die Ursache ist nicht nachgewiesen. Weder ein neuer Navigationsfehler noch ein bereits zuvor vorhandener Framework-/Umgebungsfehler wird ohne Baseline-Reproduktion behauptet. Keine künstlichen Delays, Timeout-Erhöhungen oder sachfremden Reparaturen. Die Ursachenuntersuchung bleibt ein konkret dokumentierter Befund für AP 8a.

## Vereinfachungsbilanz

Physische Kotlin-Zeilen einschließlich Imports, Kommentaren und Leerzeilen; Produktionscode, Tests und Lehrmaterialien getrennt.

| Technische Produktionsdateien | Vor AP 7b.3 | Nach AP 7b.3 |
|---|---:|---:|
| Gemeinsame Shared-Komponenten | 3 | 3 |
| Single-Komponenten in Shared | 3 | 3 |
| Multiple-Komponenten in Shared | 0 | 7 |
| Lokale Multiple-Technik | 24 | 0 |
| Gesamt | 30 | 13 |

Technik: 1.717 → 761 Zeilen, −956. Mit Keys/AppNavigation aller fünf Referenzanwendungen: 2.686 → 1.751 Zeilen, −935. Explizite App-Konfiguration erklärt den Unterschied.

Gegenüber dem tatsächlichen Ausgang c458552e vor AP 7b.1: 42 → 13 technische Dateien (−29), 2.388 → 761 technische Zeilen (−1.627). Mit Integrationsdateien: 52 → 23 Dateien und 3.347 → 1.751 Zeilen (−1.596). A5_13 ist nicht enthalten.

Navigations-Testquellen aller fünf Referenzen plus Shared, einschließlich Fixtures und verbleibender App-Integration: 45 → 37 Dateien, 8.365 → 6.828 Zeilen (−1.537). Doppelte technische Tests sind zentralisiert; zusätzliche Konfigurations-/Fallback-/Display-Fälle erweitern die Prüfziele.

TeachingMaterials: 18 → 19 Markdown-Dateien, 9.841 → 11.354 physische Zeilen (+1.513). Enthalten sind vollständige produktive Quellen, technische Tests, Diagramme und dieser Bericht; der Zuwachs ist keine Vergrößerung der Produktionsarchitektur.

## Lehrmaterialien und Regeln

Vollständige aktuelle sieben Multiple-Quellen, alle drei AppNavigation-Implementierungen, acht technische Suiten und TestKeys samt Quellenpfaden/SHA-256 stehen in SharedNavigationCodeExamples.md. Die Single-Quellen bleiben unverändert gültig.

SharedNavigationDesign, MigrationPlan, Diagrams, Navigation3-README und SourceIndex unterscheiden historische Zwischenstände vom aktuellen implementierten Stand. Die Multiple-Entwürfe wurden durch tatsächliche Quellen ersetzt. Architektur-/Owner-/Save-/Cancel-/Predictive-/Restoration-/Store-Diagramme bleiben editierbar und blau; didaktische Erläuterungen und Folientexte sind im Design ergänzt. Die sechs App-READMEs, Shared-READMEs, Retrofit-Einordnung und Room-/Retrofit-Vergleich wurden aktualisiert.

AGENTS.md konsolidiert die freigegebenen allgemeinen Regeln: zentrale getrennte Single-/Multi-Varianten und eindeutige Namen, keine lokalen Kopien/Wrapper oder generische Basisklasse, interne Mutation, explizite Konfiguration, konkrete App-Keys lokal, zentrale technische Tests und lokale fachliche/App-Key-Integration. Shared-Tasks werden über bestehende App-Builds aufgerufen. Keine temporären Arbeitspaket-Ausnahmen als Dauerregel.

Historischer Befund aus AP 7b.3: SharedNavigationValidation7b2.md enthielt bereits Skriptreste/Dubletten und defekte Links und wurde damals nicht verändert. In AP 7b.4 wurde dieser Bericht unter unveränderter Erhaltung seiner fünf Ergebnistabellen bereinigt. Seine historischen Ergebnisse werden nicht als aktuelle Abschlussprüfung ausgegeben.

## Git-Abschluss und Empfehlung

Keine Änderungen an A5_01, A5_10 oder A5_13. Shared-Single-Quellen/-Tests und gemeinsame Helper bleiben bytegleich zum Ausgang. Keine Änderungen an Data-/Domain-/fachlichen ViewModels, Servern, Bibliotheksversionen oder Convention-/projektübergreifenden Testskripten.

Der Abschluss umfasst git status, git diff --stat, git diff --check, git diff --name-only, neue Dateien und git log -1 sowie den Vergleich mit den vor Arbeitsbeginn gesicherten Datei-SHA-256. Zulässige Änderungen liegen ausschließlich in Shared, A5_02, A5_11, A5_12, TeachingMaterials und AGENTS.md.

Die Multiple-Navigation ist erfolgreich zentralisiert und abschließend getestet. **AP 7b.4 wird zur Freigabe empfohlen**, mit dem sichtbaren Save-/IME-Instabilitätsbefund für AP 8a und der genannten historischen Dokumentationsbereinigung. Kein Commit, Merge, Push oder Branchwechsel.
