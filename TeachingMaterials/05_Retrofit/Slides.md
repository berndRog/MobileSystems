# Folientexte

Stand: AP 6f.2b.1, vorläufig dokumentiert.

## 1 – Room und Retrofit

Room beobachtet lokale Abfragen als Flow. Retrofit liefert eine HTTP-Antwort pro suspendierendem Read. Beide Varianten verwenden einen reaktiven UiState.

## 2 – Zustandslose REST-Persistenz

Der Server hält den fachlichen Bestand. Repository und ReadModel speichern keine Personenliste. Der aktuelle Anzeigenbestand liegt im ViewModel.

## 3 – One-Shot ReadModel

selectListItems() führt genau einen GET aus und liefert Result<List<PersonListItem>>. Die DTOs werden direkt projiziert.

## 4 – Reaktiver UiState

Ein neuer Zustand löst UI-Aktualisierung aus. listItems, isLoading und loadFailure bilden die Anzeige ab. Fehlgeschlagene Reads löschen die letzten erfolgreichen Werte nicht.

## 5 – Aktivierung einer Destination

DisposableEffect reagiert auf die tatsächliche Aktivität des Entries. Recomposition löst keinen zusätzlichen GET aus. Predictive-Back-Abbruch aktiviert die Liste nicht.

## 6 – Aktualisierung nach Schreiben

Save → Closing-Effect → Pop → aktive Liste → GET. Delete-Erfolg → neuer Read. Eine Delete-Bestätigung ist kein Undo.

## 7 – Result und Cancellation

Netzwerkfehler werden klassifiziert. Cancellation wird weitergereicht. Ein neuer Read cancelt seinen Vorgänger; verspätete Ergebnisse werden verworfen.

REST-Aufrufe starten ohne künstliche Wartezeiten. Tests verwenden Gates; Animationsdauer und Request-Laufzeit bleiben getrennt.

## 8 – Lernziele

HTTP und Room bewusst unterscheiden. Verantwortlichkeiten erklären. Explizite Aktualisierung nachvollziehen. REST, MVI, Navigation und Bildsession getrennt testen.
