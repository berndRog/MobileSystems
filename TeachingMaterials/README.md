# TeachingMaterials

Nicht die Persistenzschicht muss reaktiv sein. Die Benutzeroberfläche muss reaktiv auf Änderungen ihres UiState reagieren.

## Einstieg

- [Themen- und Quellenindex](SourceIndex.md)
- [Retrofit](05_Retrofit/README.md): [Diagramme](05_Retrofit/Diagrams.md), [Didaktik](05_Retrofit/Didactics.md), [Folien](05_Retrofit/Slides.md)
- [MVI und StateFlow](01_MVI_StateFlow/README.md)
- [Navigation 3](03_Navigation3/README.md)
- [Room und Retrofit](11_ArchitectureComparison/RoomVsRetrofit.md)

Nur Themen mit vorhandenem Inhalt besitzen ein Verzeichnis. Andere Themen sind im SourceIndex erfasst.

## Verbindliche Pflege bei jedem weiteren Arbeitspaket

Bei jedem weiteren Arbeitspaket ist zu prüfen, ob vorhandene Codebeispiele, Diagramme, didaktische Erläuterungen oder Quellenreferenzen betroffen sind.

Wenn sich die Implementierung ändert:

1. Betroffene Lehrmaterialien identifizieren.
2. Codebeispiele an den tatsächlichen Quellcode anpassen.
3. Diagramme entsprechend aktualisieren.
4. Didaktische Erläuterungen überprüfen.
5. Quellenreferenzen aktualisieren.
6. Den Bearbeitungsstatus dokumentieren.

Keine veralteten Codebeispiele als aktuelle Referenz belassen. Die Navigationsmaterialien referenzieren die implementierte Shared-Struktur; bei weiteren Änderungen Quellen und Diagramme entsprechend pflegen.

Die Git-Historie bewahrt frühere Versionen. Historische Zwischenstände werden nicht zusätzlich im aktuellen Lehrmaterialverzeichnis dupliziert. Verworfene Entwürfe mit separaten SnapshotStores oder Room als REST-Cache sind keine aktuelle Zielarchitektur.
