# Retrofit: zustandslose REST-Persistenz

Sprachstand AP 8b: Deutsche Quellcodekommentare und aktualisierte vollständige Beispiele; Architektur und fachliches Verhalten unverändert. [Prüfbericht](../10_Testing/LanguageConsolidationValidation_ger.md).

Referenz: A5_10_PeopleRetrofit, AP 6f.2b.1. [Geprüfter Stand](Validation.md).

HTTP beschreibt Request und Response. Ein suspendierender Retrofit-Aufruf liefert eine Antwort oder wirft eine Exception. Er meldet spätere Serveränderungen nicht automatisch.

| Komponente | Aufgabe |
|---|---|
| IPersonWebservice | HTTP-Pfade, JSON, Multipart und Response-Verträge |
| PersonRepository | Einzelabruf, Create/Update/Delete und Serverbildabläufe |
| PersonReadModel | Ein GET je selectListItems(), direkte DTO-Projektion |
| PeopleViewModel | Reaktiver UiState, Jobs, Result-Verarbeitung und Intents |
| PeopleAdapter | Lifecycle-Collection, Aktivierung, Effects und lokales Scaffold |
| API | Führende fachliche Datenhaltung |

Das ReadModel hält keinen Bestand. Die Sortierung der einzelnen Antwort nach Nachname/Vorname ohne Beachtung der Großschreibung erhält die bisherige Darstellung. Listen verwenden PersonDto → PersonListItem; Details verwenden PersonDto ↔ Person ↔ PersonForm. Remote-DTOs gelangen nicht in Screens.

Aktivierung der Liste startet Read. Save und Cancel führen durch fachliche Closing-Effects zurück; die erneute Aktivierung löst den nächsten GET aus. Nach erfolgreichem Delete startet das Listen-ViewModel selbst einen Read. Recomposition allein startet keinen Request. Die Navigationstechnik kennt keine REST-Operationen.

resultOf reicht Cancellation weiter und klassifiziert gewöhnliche Netzwerkfehler über NetworkExceptionMapper. Persistente Ladefehler stehen in loadFailure; die letzten listItems bleiben gespeichert. Die bestehende Fehleransicht bietet Retry. Schreibfehler und Erfolgsnachrichten verwenden Effects.

Ein neuer Read cancelt den vorherigen Job. ensureActive verhindert die Veröffentlichung verspäteter Antworten. Die Job-Identität schützt isLoading vor einem alten Abschluss. Es gibt keine globale Request-Koordination.

JSON und Bildoperationen bleiben unabhängige HTTP-Anfragen. NonCancellable schützt den vorhandenen Create-Kompensationsversuch, garantiert aber keinen erfolgreichen Rollback.

Weiter: [vollständige Beispiele](CodeExamples.md), [Diagramme](Diagrams.md), [Erläuterungen](Didactics.md), [Folien](Slides.md), [Quellen](SourceReferences.md).

REST-Lese- und Schreiboperationen enthalten keine künstlichen Wartezeiten. AppTiming ist ausschließlich für Navigationstransitionen zuständig; die fachlichen ViewModels erhalten keinen Timing-Parameter. Tests koordinieren laufende Requests mit kontrollierten Gates.

AP 7b.3: Auch die Multiple-Navigation für Room (A5_02), Retrofit (A5_11) und Paging (A5_12) liegt zentral in Shared. Fachliche Datenquellen bleiben unabhängig: keine REST- oder Paging-Verantwortlichkeit in der Navigation. [Quellen, Diagramme und aktuelle Prüfungen](../03_Navigation3/SharedNavigationValidation7b3.md).

Aktueller Navigationsstand AP 7b.4: beide Varianten liegen in Shared; [endgültige Architektur und Abnahme](../03_Navigation3/SharedNavigationValidation7b4.md). Der Vergleich von Room-Flows und Retrofit-One-Shot Reads bleibt davon unabhängig.
