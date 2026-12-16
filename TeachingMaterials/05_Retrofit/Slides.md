# Folientexte

Stand: AP 11.9. Die Texte sind eine Grundlage für neue Folien. Vorhandene Präsentationen bleiben unverändert.

## 1 – Room und Retrofit

- Room beobachtet eine Abfrage und meldet jede Änderung als Flow.
- Retrofit liefert eine Antwort pro Aufruf.
- In beiden Projekten reagiert die Oberfläche auf den UiState.

> **Kernaussage:** Reaktiv ist die Oberfläche, nicht die Datenquelle.

## 2 – Webservice

- Ein Interface beschreibt die Endpunkte der API.
- Annotationen nennen Methode, Pfad und Body.
- Jeder Aufruf ist eine suspend-Funktion.

## 3 – Ein Abruf, ein Ergebnis

- `selectListItems()` sendet genau ein GET.
- Der Server liefert die Liste sortiert.
- Das Ergebnis ist ein `Result<List<PersonListItem>>`.

## 4 – Wann lädt die Liste neu?

- Die Liste wird aktiv → `Read` → GET
- Eine Person ist gelöscht → GET
- Eine Recomposition löst keinen Request aus.

## 5 – Erst das Bild, dann die Person

1. `POST /images` → Die API liefert eine URL.
2. `POST` oder `PUT /people` mit dieser URL

- Ohne erfolgreichen Upload folgt kein Request für die Person.
- Ein Bild ohne Person ist harmlos. Eine Person mit falschem Verweis ist es nicht.

## 6 – Wann lohnt sich ein Use Case?

- A5_01: ein Write → kein Use Case
- A5_10: zwei Requests in fester Reihenfolge → `PersonUcSave`
- Editor und Seeding verwenden denselben Use Case.

## 7 – PUT ersetzt alles

| Ziel | `imageUrl` im Request |
|---|---|
| Bild behalten | vorhandene URL |
| Bild ersetzen | URL des neuen Bildes |
| Bild entfernen | fehlt |

## 8 – Fehler

- `resultOf` macht aus einer Exception ein Result.
- Der `NetworkExceptionMapper` unterscheidet zum Beispiel Timeout und HTTP-Status.
- HTTP 404 beim Laden heißt: Diese Person gibt es nicht. Das ist `success(null)`.
- Nach einem Fehler beim Speichern bleibt das Formular erhalten.

## 9 – Suche in einer fremden API (A5_11)

- Query-Parameter stehen in der URL, der API-Schlüssel im Header.
- Tippen ändert nur den Text. Erst „Suchen“ sendet einen Request.
- Eine neue Suche bricht die laufende ab.
- Laden, Fehler, keine Treffer und Liste sind vier verschiedene Anzeigen.

> **Kernaussage:** Eine leere Liste ist kein Fehler. Die Oberfläche muss beides unterscheiden.

## 10 – Seiten nachladen (A5_12)

- Die `PagingSource` lädt eine Seite und nennt die nächste.
- Der `Pager` entscheidet, wann er sie braucht.
- `refresh` gehört zur ersten Seite, `append` zu jeder weiteren.
- `cachedIn` hält die Seiten, solange das ViewModel lebt.

> **Kernaussage:** Ein Fehler beim Nachladen darf die vorhandenen Treffer nicht entfernen.

## 11 – Lernziele

- Sie können Room und REST als Datenquellen vergleichen.
- Sie können die Reihenfolge von Upload und Speichern begründen.
- Sie können erklären, wann ein Use Case sinnvoll ist.
- Sie können ein leeres Ergebnis von einem Fehler unterscheiden.
- Sie können die erste und jede weitere Seite in der Oberfläche unterscheiden.
