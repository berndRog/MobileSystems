# Navigation 3: persistenzunabhängige Technik

Ist-Referenz: AP 7b.2 auf Basis von c525b58c. Gemeinsame Helfer und Single-Navigation sind in Shared implementiert; die Multiple-Variante bleibt AP-7a-Entwurf. Aktuelle Prüfungen sind getrennt von historischen AP-7a-/7b.1-Nachweisen dokumentiert.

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

AppTiming steuert in A5_10 ausschließlich die unveränderte Animationsdauer. Fachliche ViewModels haben keine Timing-Abhängigkeit; A5_01 und A5_10 verwenden dieselbe zentrale Single-Navigation. Projektweite Regeln: [AGENTS.md](../../AGENTS.md).

## Shared-Architektur: AP-7a-Plan und Umsetzung

**Common und Single sind implementiert und geprüft. Multiple bleibt Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

- [Entscheidung, Bytevergleiche, öffentliche APIs, Gradle und Serialisierungsbelege](SharedNavigationDesign.md)
- [Implementierte Common-/Single-Quellen, App-Integration und Tests sowie Multiple-Entwürfe](SharedNavigationCodeExamples.md)
- [Editierbare Architektur- und Ablaufdiagramme mit markiertem Umsetzungsstand](SharedNavigationDiagrams.md)
- [AP 7b.1–7b.4, vollständige Testzuordnung und erwartete Dateibilanz](SharedNavigationMigrationPlan.md)

SingleNavigationState/SingleNavigator/SingleNavDisplay und MultiNavigationState/MultiNavigator/MultiNavDisplay bleiben eigenständige Varianten. Start-Key bzw. geordnete TopLevelKeys und Animationsdauer werden von der Anwendung geliefert. Die drei gemeinsamen Helfer liegen im gemeinsamen Navigation-Package.

Die typisierte Top-Level-Auswahl bleibt vorgesehen. Das offene TopLevelKey-Interface wird mit dem vorhandenen Android-NavKeySerializer verwendet; eine neue Registry ist nicht erforderlich. Der Bibliotheksquellcode begründet dies, der Multiple-Restoration-Nachweis folgt in AP 7b.3; Single ist mit echten App-Keys geprüft.

Common- und Single-Referenzen sowie ihre Codekopien verweisen auf tatsächlich implementierte Quellen. Nur die Multiple-Shared-Pfade sind noch Zielpfade. Die verbleibenden Entwurfsabschnitte werden mit AP 7b.3 anhand des implementierten und getesteten Stands konsolidiert.

A5_13 migriert später in AP 6f.4 direkt auf Shared; eine weitere lokale Kopie der Multiple-Backstack-Technik entfällt.

## Produktiver Zwischenstand AP 7b.1 (historisch)

Die drei gemeinsamen Shared-Quellen und der zentrale BackStackOperationsTest sind implementiert. Die fünf lokalen Helper-Kopien sind eine explizit befristete Ausnahme bis AP 7b.2/7b.3; Variantenklassen bleiben noch lokal. [Historischer AP-7b.1-Prüfbericht](SharedNavigationValidation7b1.md).

## Implementierte Single-Variante AP 7b.2

[Prüfbericht, öffentliche Schnittstellen, modulübergreifende Restoration und Bilanz](SharedNavigationValidation7b2.md). Vollständige aktuelle Single-Quellen, beide AppNavigation-Integrationen und technische Tests stehen in [CodeExamples](SharedNavigationCodeExamples.md). A5_01 und A5_10 haben keine lokalen technischen Navigationskopien mehr. Read und CancelRead bleiben fachliche REST-Intents im A5_10-Adapter/ViewModel.
