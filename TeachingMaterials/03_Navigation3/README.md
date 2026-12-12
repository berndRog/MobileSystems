# Navigation 3: persistenzunabhängige Technik

Ist-Referenz: Commit c458552e einschließlich AP 6f.2b.1. Status: Vorläufig dokumentiert. AP 7b.1 hat die gemeinsamen Animationen und PopReason nach Shared verschoben; Varianten-State, Navigator und Display bleiben lokal. AP 7a war ausschließlich Entwurf; aktuelle AP-7b.1-Prüfungen werden getrennt dokumentiert.

A5_01 und A5_10 verwenden einen Single Backstack. A5_02, A5_11 und A5_12 verwenden getrennte Backstacks pro TopLevelKey. NavigationKeys und AppNavigation gehören zur Anwendung. NavigationState, Navigator und Display kennen weder REST noch ReadModels.

NavigationState beantwortet die reaktive Aktivitätsabfrage mit vollständiger Besuchsidentität. Navigator weist verdeckte, entfernte und veraltete Absender ab und schützt die Root-Destination. AppNavDisplay verwendet ausdrückliche Back-Callbacks und Enter-, Pop- und Predictive-Pop-Transitionen.

SaveableStateHolder- und ViewModelStore-Decorators erhalten Entry-Zustände. Multiple Backstacks werden dauerhaft getrennt dekoriert. Owner bezeichnet den Ursprungsstack eines Besuchs, nicht automatisch dessen fachliche Zielklasse.

Im PeopleAdapter von A5_10 löst nur isActiveDestination den fachlichen Read aus. Das gehört nicht in den Navigator. Während einer abgebrochenen Predictive-Back-Vorschau bleibt der aktive Key erhalten. Beim Rücksprung erfolgt erst fachliches Closing, dann Navigation, dann erneutes Lesen.

```mermaid
flowchart LR
   S[NavigationState: aktiver Key] --> A[PeopleAdapter: Aktivierung]
   A --> I[PeopleIntent.Read]
   I --> V[PeopleViewModel]
   V --> R[One-Shot ReadModel]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef data fill:#dcfce7,stroke:#16a34a
   class S,A,I,V ui
   class R data
```

[SourceIndex](../SourceIndex.md) enthält konkrete Produktions- und Testpfade. Restoration-Tests prüfen Compose-Zustandswiederherstellung, keinen vollständigen Process Death. Paging-Daten im Speicher sind nicht automatisch durch Backstack-Restoration wiederhergestellt.

Nach AP 7b müssen Quellenpfade, Codebeispiele und Diagramme an die endgültige Shared-Struktur angepasst werden. Bis dahin wird keine generische Single-/Multiple-Basisklasse vorausgesetzt.

AppTiming steuert in A5_10 ausschließlich die unveränderte Animationsdauer. Fachliche ViewModels haben keine Timing-Abhängigkeit; die technische Navigation bleibt byteidentisch mit A5_01. Projektweite Regeln: [AGENTS.md](../../AGENTS.md).

## Shared-Architekturentwurf AP 7a

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

- [Entscheidung, Bytevergleiche, öffentliche APIs, Gradle und Serialisierungsbelege](SharedNavigationDesign.md)
- [Vollständige zukünftige Shared- und App-Quellen sowie TestKeys und Modulgrenzen-Test](SharedNavigationCodeExamples.md)
- [Elf editierbare Architektur- und Ablaufdiagramme](SharedNavigationDiagrams.md)
- [AP 7b.1–7b.4, vollständige Testzuordnung und erwartete Dateibilanz](SharedNavigationMigrationPlan.md)

SingleNavigationState/SingleNavigator/SingleNavDisplay und MultiNavigationState/MultiNavigator/MultiNavDisplay bleiben eigenständige Varianten. Start-Key bzw. geordnete TopLevelKeys und Animationsdauer werden von der Anwendung geliefert. Die drei gemeinsamen Helfer liegen im gemeinsamen Navigation-Package.

Die typisierte Top-Level-Auswahl bleibt vorgesehen. Das offene TopLevelKey-Interface wird mit dem vorhandenen Android-NavKeySerializer verwendet; eine neue Registry ist nicht erforderlich. Der Bibliotheksquellcode begründet dies, der modulübergreifende Restoration-Nachweis steht in AP 7b noch aus.

Die bisherigen app-lokalen Referenzen und AP-6-Codebeispiele bleiben bis zur Implementierung gültig. Neue Shared-Pfade in den Entwürfen sind Zielpfade, keine bereits vorhandenen Dateien. Nach AP 7b werden diese Abschnitte mit dem implementierten, getesteten Stand und dessen Quellen/Prüfsummen konsolidiert.

A5_13 migriert später in AP 6f.4 direkt auf Shared; eine weitere lokale Kopie der Multiple-Backstack-Technik entfällt.

## Produktiver Zwischenstand AP 7b.1

Die drei gemeinsamen Shared-Quellen und der zentrale BackStackOperationsTest sind implementiert. Die fünf lokalen Helper-Kopien sind eine explizit befristete Ausnahme bis AP 7b.2/7b.3; Variantenklassen bleiben noch lokal. [Aktueller Prüfbericht und Quellen](SharedNavigationValidation7b1.md).
