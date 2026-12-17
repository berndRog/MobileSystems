# Navigation 3 – zentrale Technik, lokale Fachlichkeit

Stand AP 7b.4, Basis `61f1feb3`. Shared enthält genau 13 technische Kotlin-Dateien: drei gemeinsame Helfer, drei Single- und sieben Multiple-Komponenten. A5_01/A5_10 verwenden Single, A5_02/A5_11/A5_12 Multiple. Die Datenquelle beeinflusst die Navigationstechnik nicht.

In jeder der fünf migrierten Anwendungen verbleiben ausschließlich NavigationKeys.kt und comp/AppNavigation.kt. Dort bleiben konkrete serialisierbare Keys, Visit-Identität, App-Resources, EntryProvider, Koin-ViewModels, fachliche Callbacks und gemeinsamer Snackbar-Zustand. A5_13 folgt später direkt auf Shared und wird hier nicht verändert.

## Maßgebliche Unterlagen

- [Endgültige Architektur und öffentliche Verträge](SharedNavigationDesign.md)
- [13 vollständige technische Komponenten, alle fünf AppNavigation-Implementierungen, zentrale Tests und echte App-Key-Restoration mit SHA-256](SharedNavigationCodeExamples.md)
- [Elf kompakte blaue Mermaid-Diagramme](SharedNavigationDiagrams.md)
- [Abgeschlossene Migration, Zuordnung aller 46 ursprünglichen Tests und Abnahmekriterien](SharedNavigationMigrationPlan.md)
- [Aktuelle vollständige Modulprüfungen, Risiken und Endbilanz AP 7b.4](SharedNavigationValidation7b4.md)

## Lernpfad

Keys und Visit-Identität → lesender NavigationState → bewachter Navigator → AppNavigation → Display/Decorators → Restoration. Multiple ergänzt statische TopLevel-Konfiguration, Owner, typisierte Auswahl, unabhängige Historien und Start-Präfix.

Nur der aktive Entry darf fachlich navigieren und einen SnackbarHost komponieren. Der fachliche Abschluss läuft vor dem Navigationscallback. A3_03, A3_04, A3_05, A4_01, A5_01, A5_02 und A5_10 melden ihn mit den Effects Saved und Cancelled. AppNavigation übersetzt sie in PopReason.SAVE und PopReason.CANCEL. A5_13 ist noch nicht umgestellt und verwendet dafür BackReason. Navigatoren kennen keine Repositories, ReadModels, Paging, Bildsessions oder fachlichen ViewModels. In A5_10 sendet der Adapter Read, sobald die Liste aktiv wird.

Technische Tests liegen in Shared; echte App-Key-Restoration und fachliche Integration bleiben in den Anwendungen. StateRestorationTester ist kein vollständiger Process-Death-Nachweis. ViewModels und Paging-Seiten sind nicht allein durch einen gespeicherten Backstack dauerhaft persistiert.

## Historische Laufnachweise

- [AP 7b.1](SharedNavigationValidation7b1.md)
- [AP 7b.2 – von Gesprächs-/Skriptfragmenten bereinigt, historische Ergebnistabellen unverändert](SharedNavigationValidation7b2.md)
- [AP 7b.3 – einschließlich der beobachteten Save-/IME-Instabilität](SharedNavigationValidation7b3.md)

Historische Zahlen sind keine aktuellen AP-7b.4-Ergebnisse. Die Git-Historie bewahrt frühere Entwürfe; aktuelle Materialien enthalten keine widersprüchlichen parallelen Implementierungsstände. Die ausführliche themenübergreifende Aufbereitung folgt AP 9.
