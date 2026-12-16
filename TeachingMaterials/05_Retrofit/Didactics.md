# Didaktische Erläuterungen

Stand: A5_10 nach AP 11.9, A5_11 nach Commit `5f3d4b5d`, A5_12 nach Commit `5ea14bc4`. Der Code zu A5_10 steht in [CodeExamples](CodeExamples.md). Die Abschnitte zu A5_11 verweisen auf das [Projekt](../../A5_11_NewsApiRetrofit/readme511_ger.md).

## HTTP muss keine Datenbank nachahmen

Room kann eine Abfrage beobachten und meldet jede Änderung. Ein GET liefert genau eine Antwort. Für dieses Beispiel genügt ein neuer Abruf, sobald die Liste aktiv wird. Es gibt keinen Push vom Server, kein regelmäßiges Nachfragen und keinen zweiten Datenbestand in der App.

## Der StateFlow liegt im ViewModel

Die Oberfläche reagiert auf den UiState. Darin stehen Liste, Ladeanzeige und Ladefehler. Das ReadModel braucht dafür keinen Flow. Reaktiv ist die Oberfläche, nicht die Datenquelle.

## Wann die Liste neu lädt

Der Adapter sendet `Read`, sobald die Liste aktiv wird. `LaunchedEffect` hängt am ViewModel und an `isActiveDestination`. Eine Recomposition ändert beide nicht und löst deshalb keinen Request aus.

Nach dem Löschen bleibt die Liste aktiv. Das ViewModel lädt sie dann selbst neu. Scheitert nur dieses Neuladen, ist das ein Ladefehler. „Erneut versuchen“ wiederholt nur den Abruf und löscht nicht noch einmal.

Beim Neuladen bleibt die alte Liste sichtbar. Verschwände sie für einen Moment, ginge die Scrollposition verloren.

## Ein neuer Abruf ersetzt den alten

`readPeople()` bricht zuerst den laufenden Job ab. Das ReadModel wirft dann eine `CancellationException`. Weder `onSuccess` noch `onFailure` läuft. Der alte Abruf kann den UiState deshalb nicht mehr ändern. Zusätzliche Prüfungen sind nicht nötig, weil das ReadModel den Vertrag für Result einhält.

## Warum erst das Bild und dann die Person

Eine Person mit einem Verweis auf ein fehlendes Bild wäre falsch gespeichert. Ein Bild ohne Person ist dagegen harmlos. Es belegt nur Speicherplatz. Deshalb kommt der Upload zuerst.

Die umgekehrte Reihenfolge braucht mehr Code. Scheitert der Upload nach dem Anlegen der Person, müsste die App die Person wieder löschen. Auch dieses Löschen kann scheitern.

## Wann ein Use Case sinnvoll ist

In A5_01 besteht Speichern aus einem Write. Ein Use Case würde den Aufruf nur weitergeben. Hier gehören zwei Requests in fester Reihenfolge zusammen. Diese Regel steht in `PersonUcSave`. Editor und Seeding verwenden denselben Use Case.

Laden und Löschen bestehen aus einem Request. Sie haben deshalb keinen Use Case.

## Zwei Requests sind keine Transaktion

Scheitert erst das Speichern der Person, liegt das Bild schon auf dem Server. Ein neuer Versuch lädt es noch einmal hoch. Das überzählige Bild bleibt liegen. Der Server könnte solche Bilder später aufräumen. Das Lehrbeispiel verzichtet darauf.

Bricht die Verbindung nach dem Senden ab, weiß die App nicht, ob der Server gespeichert hat. Erst ein neuer Abruf zeigt den tatsächlichen Stand.

## Lokaler Pfad und URL

Das Formular hält nur einen Bildpfad. Vor dem Speichern kann er auf eine neue lokale Datei zeigen, danach enthält er eine URL des Servers. `isLocalImagePath()` unterscheidet beide Fälle an einer Stelle.

Nach einem erfolgreichen Speichern löscht der Use Case die lokale Datei. Der Server besitzt das Bild dann. In A5_01 bleibt die Datei erhalten, weil die Datenbank auf sie verweist.

## Kein Bild

Json aus Shared lässt `null`-Werte weg. Die API wertet ein fehlendes `imageUrl` als „kein Bild“. Das passt zu PUT, denn PUT ersetzt die ganze Person. Wer das Bild behalten will, sendet die vorhandene URL mit.

## Beispieldaten beim ersten Start

Das Seeding dauert einige Sekunden. Würde die Liste gleichzeitig laden, bliebe sie leer. REST meldet die neuen Personen ja nicht. `MainActivity` wartet deshalb auf das Seeding. In A5_01 ist das nicht nötig, dort meldet Room jede neue Zeile.

## Keine künstlichen Wartezeiten

In A5_01 machen Wartezeiten das Laden sichtbar. Hier dauern die Requests so lange, wie sie wirklich dauern. Tests halten einen Request mit `CompletableDeferred` an und prüfen so den Zustand während des Ladens.

## A5_11: Eine Liste laden oder neu suchen

In A5_10 lädt die App dieselbe Liste noch einmal. Die alten Werte sind fast immer noch richtig. Deshalb bleiben sie sichtbar. In A5_11 gehören die alten Treffer zu einem anderen Suchbegriff. Sie wären unter dem neuen Begriff falsch. Deshalb leert eine neue Suche die Liste sofort.

In beiden Projekten bricht ein neuer Abruf den laufenden ab.

## A5_11: Leer ist nicht gescheitert

Eine leere Fläche kann dreierlei bedeuten: noch nicht gesucht, nichts gefunden oder Fehler. Der Nutzer kann das nicht erkennen. `hasSearched` und `loadFailure` machen den Unterschied im UiState sichtbar. Der Screen zeigt für jeden Fall etwas anderes.

## A5_11: Daten aus einer fremden API

Die eigene PeopleApi hält sich an einen gemeinsamen Vertrag. Bei einer fremden API kann jedes Feld fehlen, und ein Artikel kann doppelt vorkommen. Das Mapping und das ReadModel räumen an der Grenze auf. Danach braucht der Rest der App diese Fälle nicht mehr zu prüfen.

## A5_11: Der API-Schlüssel

Der Schlüssel steht in `local.properties` und nicht im Repository. Ein Interceptor setzt ihn in den Header. In der URL hätte er nichts verloren, denn URLs landen leicht in Logs.

Ganz geheim ist er trotzdem nicht. Er steckt in jeder APK. Wer das vermeiden will, braucht einen eigenen Server zwischen App und Dienst.

## A5_12: Wer entscheidet, wann geladen wird?

In A5_11 löst das ViewModel jeden Request selbst aus. In A5_12 schreibt die App nur noch, **wie** eine Seite geladen wird. **Wann** das geschieht, entscheidet Paging anhand der Scrollposition. Die App gibt Kontrolle ab und spart dafür Code für Seitenzähler, Ladezustand und Retry.

## A5_12: Erste Seite und weitere Seiten

Ein Fehler auf Seite 1 und ein Fehler auf Seite 4 sind für den Nutzer verschieden. Bei Seite 1 hat er noch nichts. Der Fehler darf den ganzen Platz einnehmen. Bei Seite 4 hat er schon 60 Treffer. Sie dürfen nicht verschwinden. Paging trennt deshalb `refresh` und `append`, und der Screen zeigt beide an verschiedenen Stellen.

Eine Falle: Paging behält die alten Treffer, bis die neue erste Seite da ist. Nach einer neuen Suche stünden sie unter dem falschen Suchbegriff. Der Screen fragt deshalb zuerst `refresh` ab.

## A5_12: Ein Flow ist nicht immer reaktiv

Room und Paging liefern beide einen Flow. Room sendet, wenn sich Daten ändern. Paging sendet, wenn der Nutzer scrollt. Eine neue Nachricht auf dem Server bemerkt die App in beiden News-Projekten erst bei der nächsten Suche.

## A5_12: Cache oder Datenbank?

Ein Cache spart Zeit und Requests. Sein Inhalt darf jederzeit verschwinden, denn die App kann ihn neu laden. Eine Datenbank speichert, was der Nutzer behalten will. Deshalb liegen Seiten und Bilder im Cache, die gespeicherten Artikel aber in Room.
