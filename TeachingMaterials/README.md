# TeachingMaterials

Version: AP 6f.2b.1, Arbeitsstand auf Basis von `0215d168`, noch nicht committed.
Status: Vorläufig dokumentiert. Laufnachweise: [Validation](05_Retrofit/Validation.md).

Nicht die Persistenzschicht muss reaktiv sein. Die Benutzeroberfläche muss reaktiv auf Änderungen ihres UiState reagieren.

## Einstieg

- [Themen- und Quellenindex](SourceIndex.md)
- [Retrofit](05_Retrofit/README.md): [Code](05_Retrofit/CodeExamples.md), [Diagramme](05_Retrofit/Diagrams.md), [Didaktik](05_Retrofit/Didactics.md), [Folien](05_Retrofit/Slides.md), [Quellen](05_Retrofit/SourceReferences.md)
- [MVI und StateFlow](01_MVI_StateFlow/README.md)
- [Navigation 3](03_Navigation3/README.md)
- [Room und Retrofit](11_ArchitectureComparison/RoomVsRetrofit.md)

Nur Themen mit vorhandenem Inhalt besitzen ein Verzeichnis. Andere Themen sind im SourceIndex erfasst. Der Index dokumentiert Quellen, keine in diesem Arbeitspaket neu ausgeführten Tests anderer Projekte.

## Verbindliche Pflege bei jedem weiteren Arbeitspaket

Bei jedem weiteren Arbeitspaket ist zu prüfen, ob vorhandene Codebeispiele, Diagramme, didaktische Erläuterungen oder Quellenreferenzen betroffen sind.

Wenn sich die Implementierung ändert:

1. Betroffene Lehrmaterialien identifizieren.
2. Codebeispiele an den tatsächlichen Quellcode anpassen.
3. Diagramme entsprechend aktualisieren.
4. Didaktische Erläuterungen überprüfen.
5. Quellenreferenzen aktualisieren.
6. Den Bearbeitungsstatus dokumentieren.

Keine veralteten Codebeispiele als aktuelle Referenz belassen. Die Navigationsmaterialien referenzieren die implementierte Shared-Struktur; bei weiteren Änderungen Quellen, Prüfsummen und Diagramme entsprechend pflegen.

Die Git-Historie bewahrt frühere Versionen. Historische Zwischenstände werden nicht zusätzlich im aktuellen Lehrmaterialverzeichnis dupliziert. Verworfene Entwürfe mit separaten SnapshotStores oder Room als REST-Cache sind keine aktuelle Zielarchitektur.

## Konsolidierung

- AP 9a: Vollständige Quellcodebeispiele.
- AP 9b: Konsolidierte Architektur- und Ablaufdiagramme.
- AP 9c: Didaktische Erläuterungen und Folientexte.
- AP 9d: Konsistenzprüfung gegen den finalen getesteten Git-Stand.

Die Quellcodeauszüge enthalten Dateipfade und SHA-256-Prüfsummen. Eine endgültige Commit-Zuordnung wird erst nach einem tatsächlich vorhandenen Commit ergänzt.

Verbindliche projektweite Regeln stehen in [AGENTS.md](../AGENTS.md). Die Abschluss-Ergänzung von AP 6f.2b.1 entfernt künstliche REST-Verzögerungen aus A5_10; AppTiming bleibt ausschließlich für Animationen erhalten.
