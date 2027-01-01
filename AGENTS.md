# Verbindliche Arbeitsregeln für MobileSystems

Diese Regeln gelten für weitere Arbeitspakete im Projektbaum. Änderungen erfolgen ausschließlich im jeweils freigegebenen Umfang. Bestehende Abweichungen in anderen Lehrprojekten rechtfertigen keine ungefragten Änderungen.

## AGENTS.md lesen und pflegen

Vor Beginn jedes Arbeitspakets diese zentrale AGENTS.md lesen und sämtliche Regeln berücksichtigen. Nach Abschluss prüfen, ob neue, allgemein gültige und freigegebene Architekturentscheidungen oder Coding Conventions vorliegen.

Nur freigegebene, projektübergreifend relevante Regeln aufnehmen. Bestehende Regeln bei Bedarf präzisieren oder aktualisieren; widersprüchliche und obsolete Festlegungen entfernen. Redundante Einträge vermeiden und die Datei kompakt, eindeutig und widerspruchsfrei halten.

Keine vorläufigen Architekturentwürfe, temporären Aufgaben oder projektspezifischen Implementierungsdetails aufnehmen. Änderungen an AGENTS.md im Abschlussbericht dokumentieren.

## Arbeitsaufträge

Aufträge und Berichte liegen lokal in `Arbeitsauftraege/` (nicht versioniert).
Ein Agent bearbeitet nur den Auftrag, den Bernd ihm nennt, und legt seinen
Bericht unter `Arbeitsauftraege/Berichte/` ab.

## Persistenz und Zustandsverarbeitung

- Keine künstlichen `delayRead`- oder `delayWrite`-Verzögerungen bei REST-Lese- oder Schreiboperationen. Laufende Requests werden in Tests durch kontrollierte Gates dargestellt. Konfigurierbare Animationsdauern bleiben davon unabhängig.
- Room-ReadModels liefern reaktive Flows.
- Retrofit-ReadModels verwenden grundsätzlich suspendierende One-Shot Reads. Paging bleibt eine eigenständige Variante.
- Keine Simulation einer reaktiven Room-Datenquelle mittels SnapshotStores.
- Relationale Leseprojektionen gehören auf den Server; keine Nachbildung relationaler Abfragen durch vollständige Client-Bestände.
- Immutable UiStates und StateFlow im ViewModel verwenden. Veränderbare StateFlows bleiben privat.
- Keine redundanten privaten `isLoading`- oder `isSaving`-Variablen neben dem UiState.
- Suspendierende Repository-, ReadModel- und Use-Case-Funktionen liefern
  erwartbare Fehler als `Result.failure`. Eine `CancellationException` wird
  geworfen und niemals in ein Result verpackt. `resultOf` in Shared
  unterstützt diesen Vertrag.
- Die Komponente, die ein Result erzeugt, ist für die Einhaltung des Vertrags
  verantwortlich. Aufrufer vertragskonformer Funktionen prüfen nicht erneut
  auf eine enthaltene `CancellationException`.
- ViewModels werten ein Result nur mit `onSuccess` und `onFailure` aus. Sie
  enthalten kein `try`, `catch` oder `finally`. `try` und `catch` stehen in
  Repositories, ReadModels, Use Cases, im Bildspeicher und in anderen
  Komponenten, die ein Result liefern. Sehr unwahrscheinliche Fehler ohne
  Datenverlust werden nicht eigens abgefangen. Ausnahme ist A4_02: Das
  ViewModel ruft CameraX direkt auf und behandelt dessen Fehler selbst.
- Prüfungen des Coroutine-Kontexts nach einer Suspension bleiben davon
  unabhängig. Sie sind nur dort erforderlich, wo ein spätes Ergebnis sonst
  unerwünschte Zustandsänderungen, Effects oder weitere Schreiboperationen
  auslösen könnte. Jede dieser Prüfungen wird im Architekturentwurf einzeln
  begründet.

## Navigation

- Navigationstechnik bleibt persistenzunabhängig und kennt keine Repositories, ReadModels oder fachlichen ViewModels.
- Single- und Multiple-Backstack-Navigation bleiben getrennte Varianten. Keine gemeinsame generische Basisklasse erzwingen.
- Gemeinsame Single- und Multiple-Navigation wird zentral in Shared gepflegt. Keine lokalen Kopien gemeinsamer Navigationstechnik oder Kompatibilitäts-Wrapper; noch nicht migrierte Projekte nur im freigegebenen Umfang ändern.
- Konkrete serialisierbare NavKeys, fachliche Parameter, Icons und Labels bleiben in NavigationKeys der Anwendungen; EntryProvider, ViewModels und fachliche Callbacks bleiben in AppNavigation.
- Eindeutige Klassennamen verwenden: SingleNavigationState/SingleNavigator/SingleNavDisplay beziehungsweise MultiNavigationState/MultiNavigator/MultiNavDisplay. Die Anwendung übergibt StartKey beziehungsweise statische geordnete TopLevelKeys sowie die Animationsdauer explizit.
- Backstacks sind öffentlich nur lesbar; Mutation und PopReason-Setter bleiben modulintern. Fachliche Navigation wird über App-Callbacks mit der technischen Navigation verbunden.
- Technische Navigationstests liegen in Shared; fachliche Integration und Restoration mit echten App-Keys bleiben in den Anwendungen.
- Shared-Gradle-Tasks über einen bestehenden Anwendungs-Build ausführen, beispielsweise ./gradlew -p A5_01_PeopleRoom3 :Shared:testDebugUnitTest; Shared ist kein eigenständiger Gradle-Build.

## Kotlin-Konventionen

- Private Properties von Klassen und Objects beginnen mit `_`, auch
  `private val` und `private var` im Konstruktor. Der private
  MutableStateFlow heißt `_stateFlow`, der öffentliche `stateFlow`.
  Konstanten, Top-Level-Properties und lokale Variablen haben keinen `_`.
- Drei Leerzeichen Einrückung.
- `try`, `catch` und `finally` auf eigenen Zeilen beginnen. Bei `return try` die Bindung des Rückgabewerts erhalten. Catch-Parameter `cancelled` für `CancellationException`, `exception` für `Exception` und `throwable` für `Throwable` nennen. Einen Catch-Block, der ausschließlich die `CancellationException` unverändert weiterwirft, einzeilig schreiben. Andere Catch-Blöcke mehrzeilig schreiben.
- Funktionsdeklarationen ab zwei Parametern mehrzeilig: ein Parameter pro Zeile, mit Trailing Comma. Mehrzeilige Argumentlisten ebenfalls mit Trailing Comma.
- `resultOf(block = { … })` mit genau einem Ausdruck steht in einer Zeile. Mehrzeilig nur, wenn der Block mehrere Anweisungen hat.
- Kein `.orEmpty()` und kein `?:` auf Werten, deren Typ nicht nullable ist.
- Sinnvolle Named Arguments verwenden, besonders bei gleichartigen Parametertypen oder unklarer Bedeutung.
- Keine unnötigen generischen Abstraktionen, Basisklassen, Frameworks oder DSLs.
- Im Koin-Setup nennt jede Definition ihren Typ (`single<AppTiming>`,
  `single<IPersonRepository>`, `factory<PersonUcSave>`) und jedes `get`
  seinen Typ (`get<IPersonRepository>()`, `parameters.get<Article>()`).
  Vorbild sind die Module in Shared. Diese Typangaben sind Lehrinhalt und
  werden beim Vereinfachen nicht entfernt.

## Skriptkonventionen

Jedes Skript gibt es für Bash (`scripts/`) und PowerShell
(`scripts_powershell/`) mit gleichem Verhalten. Änderungen erfolgen in beiden
Fassungen. Gemeinsame Python-Skripte brauchen keine zweite Fassung.

## Sprachkonventionen

- Kommentare im produktiven Code (`src/main`) stehen in einfachem Deutsch. Das
  gilt auch für KDocs in Shared sowie für Didaktik und Lernziele.
- Schreibe kurze Hauptsätze mit einem Gedanken pro Satz. Halte Sätze
  möglichst unter 15 Wörtern. Nenne den Handelnden und verwende aktive
  Verben. Vermeide Substantivketten und lange zusammengesetzte Wörter.
- Verwende etablierte englische Fachbegriffe unverändert und mit demselben
  deutschen Artikel. Maßgeblich ist das
  [technische Glossar](TeachingMaterials/00_Grundlagen/TechnicalGlossary_ger.md).
  Beispiele sind der Intent, der Effect, der UiState, das ViewModel, der
  Adapter, der Screen, der Entry, der Visit, der Backstack, der Use Case,
  das Repository, das ReadModel, der Flow, die Coroutine und die Snackbar.
- Code-Identifier und Testnamen sind englisch. Testkommentare und Test-KDocs
  sind in allen Projekten einschließlich Shared englisch. Given-, When- und
  Then-Markierungen bleiben erhalten.
- Bei rein sprachlichen Überarbeitungen bleibt die vollständige Folge der
  Kotlin-Tokens außerhalb von Kommentaren identisch. Technische Direktiven,
  Referenzen, auskommentierter Code und syntaktisch relevante Zeilenumbrüche
  bleiben unverändert. Das gilt auch für Logging-Texte und String-Literale.
- Im App-Code der Lehrprojekte ist Deutsch die Quelle. Eine englische Fassung
  wird daraus automatisch erzeugt und nicht von Hand gepflegt. Shared und
  Tests gehören nicht dazu.
- Englische Kommentare (Tests und erzeugte Fassung): Typnamen wie im Code
  und damit groß (`ViewModel`, `UiState`, `Flow`, `NavKey`,
  `Result`). Allgemeine Begriffe klein (intent, effect, entry, visit,
  back stack, screen, adapter, repository, use case, coroutine, snackbar).
  „intent“ meint immer den MVI-Intent, ein Android-Intent heißt
  „Android intent“. Didaktik wird zu „Teaching Notes“, Lernziele zu
  „Learning Objectives“ mit „- You can …“.

## Zuständigkeit für Kommentare und Dokumentation

Claude im Chat verantwortet Kommentare, READMEs und TeachingMaterials. Die
Überarbeitung folgt als eigenes Arbeitspaket nach der technischen Abnahme eines
Projekts. Sie ändert keinen Code. Codeprobleme werden als offene Punkte gemeldet.

Für technische Arbeitspakete von Codex und Claude Code gilt:

- Nur Kommentare anpassen, die durch die eigene Änderung falsch werden.
- Bei neuem, nicht offensichtlichem Code genügt ein kurzer Kommentar zum Warum.
- Keine neuen Didaktik-Blöcke schreiben. Vorhandene nur korrigieren, wenn sie
  durch die Änderung falsch werden.
- Betroffene Kommentare, READMEs und Lehrmaterialien im Abschlussbericht nennen.

## Quellcodedokumentation

- Im produktiven App-Code steht kein KDoc. In Shared dokumentieren KDocs die
  relevanten öffentlichen Verträge von Interfaces, Klassen und nicht
  trivialen öffentlichen Funktionen.
- Kommentare erklären das Warum einer Entscheidung. Sie stehen unmittelbar
  an der betreffenden Stelle und erläutern etwa die Reihenfolge
  von Operationen, Cancellation, Guards nach einer Suspension oder die
  Wirkung eines im Semester neuen Sprachmittels wie `by`. Das gilt auch für
  weniger offensichtliche Compose- und Android-Details wie
  `consumeWindowInsets`. Triviale Schritte brauchen keinen Kommentar.
- Ein Kommentar beschreibt den Code des eigenen Projekts. Gleicher Code erhält
  in allen Projekten denselben Kommentar. Weicht der Code ab, wird der
  Kommentar angepasst und nicht nur kopiert.
- Kommentare verweisen nur auf Projekte, die im Kurs vorher behandelt werden.
  Ausblicke auf spätere Projekte stehen in READMEs und TeachingMaterials.
- Kommentare beschreiben den aktuellen Stand und keine früheren Fassungen.
  Nummern von Arbeitspaketen gehören nicht in den Code.
- Wiederkehrende Muster erhalten an jeder Stelle denselben kurzen Hinweis,
  etwa der Recomposition-Zähler mit `SideEffect`. Unklaren oder überflüssigen
  Code im freigegebenen Umfang korrigieren oder als offenen Punkt melden.
- Nur didaktisch relevante Dateien erhalten am Dateiende einen Blockkommentar
  mit zwei Abschnitten. **Didaktik** erklärt den größeren Zusammenhang in
  wenigen kurzen Absätzen. Unter **Lernziele** stehen ein bis drei Kompetenzen
  in der Form „Sie können …“. Zeilenkommentare, KDoc und Didaktik ergänzen
  einander ohne Wiederholungen.
- In Tests KDoc auf erklärungsbedürftige Fixtures, Testhosts und Prüfkonzepte
  beschränken. Kommentare an den tatsächlichen Assertions und kontrollierten
  Abläufen orientieren.
- Zeilenkommentare sind kurz, damit der Code auf eine Folie passt: eine Zeile
  mit Stichworten statt ganzer Sätze, höchstens 100 Zeichen einschließlich
  Einrückung. Zwei Zeilen nur in Ausnahmen. Ausführliche Begründungen gehören
  in den Didaktik-Block, in READMEs oder in TeachingMaterials.
- Parameter, Properties und kurze Anweisungen erhalten den Kommentar am
  Zeilenende. Innerhalb eines Blocks, etwa einer Parameterliste, stehen diese
  Kommentare in einer gemeinsamen Spalte. Parameter von Screens markieren
  `State ↓` und `Event ↑`. Blöcke wie `when`, `if`, `launch`, Funktionen und
  Composables erhalten eine Zeile darüber. Wird die Zeile länger als 100
  Zeichen, steht der Kommentar darüber.
- Ein deutscher Begriff für einen Namen aus dem Code nennt den Namen in
  Klammern, etwa „Anlegen (Create)“.
- Result-Ketten stehen untereinander: `.onSuccess { … }` und `.onFailure { … }`
  beginnen jeweils eine eigene Zeile. Ein `if`/`else`-Ausdruck nach `=` wird
  nach dem `=` umbrochen, `if` und `else` stehen gleich eingerückt.
- KDoc und Didaktik-Blöcke haben höchstens 80 Zeichen je Zeile einschließlich
  Einrückung und Kommentarzeichen.

## Teststrategie der Lehrprojekte

### Kurstests

Kurstests vermitteln grundlegende Testverfahren. Sie sind kurz, verständlich
und exemplarisch. Etwa 10–20 Tests pro Lehrprojekt dienen als Orientierung.
Die Lernziele bestimmen, welche Testarten sinnvoll sind.

- Unit-Tests für fachliche Regeln, Mapping und Validierung.
- Repository-Tests mit Room oder einem kontrollierten HTTP-Testserver.
- ViewModel-Tests mit einfachen, vertragskonformen Fakes.
- Compose-Tests für wesentliche UI-Abläufe.
- Navigationstests für zentrale Anwendungsfälle.

### Validierungstests

Validierungstests sichern die technische Qualität der vollständigen
Musterlösung. Ihr Umfang richtet sich nach den fachlichen und technischen
Risiken. Es gibt keine feste Obergrenze. Sie prüfen insbesondere Fachverträge,
Fehlerpfade, Cancellation, Datenkonsistenz, Bildpersistenz, Navigation,
State Restoration und zentrale Lifecycle-Anforderungen.

Validierungstests prüfen beobachtbares Verhalten der Kursarchitektur. Sie
konzentrieren sich auf realistische Fehlerfälle und fachlich relevante
Risiken. Sie verlangen keine defensive Absicherung gegen hypothetische
Vertragsverletzungen. Vollständige Kombinationsmatrizen und umfangreiche
Grenzfalltests benötigen eine ausdrückliche Freigabe.

Validierungstests künftig in gekennzeichneten `validation`-Paketen
organisieren. Eine spätere Exportstrategie kann diese Tests aus dem
studentischen Lehrmaterial ausschließen.

### Result-Verträge in Tests

- Test-Fakes erfüllen die dokumentierten Verträge der ersetzten Komponenten.
  Gewöhnliche Repository-Fehler simulieren sie mit `Result.failure`.
  `CancellationException` werfen sie gemäß dem Cancellation-Vertrag weiter.
- Vertragstests sichern diese Regeln an der dafür verantwortlichen Schicht ab.
  Vertragswidrige Test-Fakes begründen keine zusätzliche defensive
  Implementierung. Weiterhin relevante Prüfziele bleiben auch bei späteren
  Architekturänderungen abgesichert.

## Didaktischer Maßstab

Die Lehrprojekte richten sich an Studierende im fünften Bachelorsemester.
Bevorzuge die einfachste fachlich korrekte Implementierung, die das jeweilige
Lernziel erfüllt. Unterscheide Lerngegenstände von bereitgestellter
Infrastruktur. Zusätzliche Abstraktionen brauchen einen nachvollziehbaren
fachlichen oder didaktischen Nutzen. Komplexitätsbudgets dienen als
Orientierung und setzen keine verbindlichen Zeilengrenzen.

Für die Lehrprojekte genügt eine Lösung, die im normalen Gebrauch korrekt
funktioniert. Seltene Grenzfälle mit harmloser Folge werden bewusst
akzeptiert und nicht durch zusätzlichen Code abgesichert, z. B. eine übrig
gebliebene Bilddatei oder eine kurze optische Änderung während einer
Animation. Zusätzliche Absicherung ist nur gerechtfertigt bei Datenverlust,
falsch gespeicherten Daten oder einem Absturz.

## Lehrmaterialien und Abschluss

Nach der technischen Abnahme betroffene Lehrmaterialien in TeachingMaterials aktualisieren: vollständige Codebeispiele, Diagramme, didaktische Erläuterungen, Folientexte, Quellenreferenzen, Prüfsummen und Bearbeitungsstatus. Keine veralteten Beispiele als aktuelle Referenz belassen.

Navigationsmaterialien referenzieren die implementierte Shared-Struktur und lokale App-Integration. Die ausführliche themenübergreifende Konsolidierung erfolgt separat im freigegebenen Umfang.

Vorhandene AI-Ausschlussregeln beachten. Testergebnisse ausschließlich aus aktuellen, tatsächlich zugänglichen Laufdaten berichten; ausgeführte Tests von UP-TO-DATE- und Cache-Ergebnissen unterscheiden. Keine Assertions abschwächen oder künstliche Testverzögerungen bzw. pauschale Timeout-Erhöhungen zur Herstellung erfolgreicher Läufe einführen.

Keine Commits, Merges, Pushes oder Branchwechsel ohne entsprechende ausdrückliche Freigabe.
