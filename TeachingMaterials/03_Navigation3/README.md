# Navigation 3 – zentrale Technik, lokale Fachlichkeit

Shared enthält die Navigationstechnik: drei gemeinsame Helfer, drei Single- und sieben Multiple-Komponenten. A3_03 bis A3_05, A4_01, A4_02, A5_01 und A5_10 verwenden Single, A5_02, A5_11, A5_12 und A5_13 Multiple. Die Datenquelle beeinflusst die Navigationstechnik nicht.

In jeder Anwendung bleiben nur NavigationKeys.kt und comp/AppNavigation.kt. Dort stehen konkrete serialisierbare Keys, Visit-Identität, App-Resources, EntryProvider, Koin-ViewModels, fachliche Callbacks und der gemeinsame Snackbar-Zustand.

## Unterlagen

- [Architektur und öffentliche Verträge](SharedNavigationDesign.md)
- [Diagramme](SharedNavigationDiagrams.md)
- [Architektur: State, Navigator und Display](SingleNavigation_Architecture.svg)
- [Guard und Visit-Identität](SingleNavigation_VisitGuard.svg)

## Lernpfad

Keys und Visit-Identität → lesender NavigationState → bewachter Navigator → AppNavigation → Display/Decorators → Restoration. Multiple ergänzt statische TopLevel-Konfiguration, Owner, typisierte Auswahl, unabhängige Historien und Start-Präfix.

Nur der aktive Entry darf fachlich navigieren. Der fachliche Abschluss läuft vor dem Navigationscallback. Die Editoren melden ihn mit den Effects Saved und Cancelled. AppNavigation übersetzt sie in PopReason.SAVE und PopReason.CANCEL. Navigatoren kennen keine Repositories, ReadModels, Paging oder fachlichen ViewModels. In A5_10 und A5_13 sendet der Adapter Read, sobald die Liste aktiv wird.

Technische Tests liegen in Shared; echte App-Key-Restoration und fachliche Integration bleiben in den Anwendungen. StateRestorationTester ist kein vollständiger Process-Death-Nachweis. ViewModels und Paging-Seiten sind nicht allein durch einen gespeicherten Backstack dauerhaft persistiert.
