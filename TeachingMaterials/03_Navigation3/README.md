# Navigation 3: persistenzunabhängige Technik

Stand: AP 6f.2b.1. Status: Vorläufig dokumentiert. Die Navigation wurde in diesem Arbeitspaket nicht geändert.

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
