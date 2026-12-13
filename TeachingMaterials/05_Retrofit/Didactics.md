# Didaktische Erläuterungen

Stand: AP 6f.2b.1. Aktueller Quellcode und Laufnachweise sind in CodeExamples.md und Validation.md verknüpft.

## HTTP muss keine Datenbank simulieren

Room kann eine Abfrage beobachten und nach lokalen Schreiboperationen automatisch invalidieren. Ein REST-GET liefert genau eine Antwort. Für diese Lehranwendung ist ein neuer GET bei Listenaktivierung ausreichend. Es gibt weder Server-Push noch Polling, Offline-Speicher oder einen zweiten fachlichen Datenbestand im Data-Layer.

## Der StateFlow liegt im ViewModel

Die UI muss auf neue Zustände reagieren. PeopleViewModel speichert listItems, isLoading und loadFailure in einem immutable PeopleUiState und veröffentlicht eine StateFlow-Ansicht. Compose sammelt diesen Zustand lifecycle-gerecht. Das ReadModel braucht dafür selbst keinen Flow.

## Repository und ReadModel

Das Repository bearbeitet Personen und Serverbilder. Das ReadModel fragt die für die Liste benötigten Werte ab. Beide verwenden den Webservice und dieselbe Fehlerklassifikation, ohne voneinander abhängig zu sein. Dadurch gibt es keine fachliche Bestandskoordination zwischen ihnen.

## Direkte Projektion

Ein PersonListItem benötigt wenige Anzeigefelder. PersonDto kann diese direkt liefern. Das vollständige Domain-Objekt ist für diese Projektion kein notwendiger Zwischenschritt. Detailformulare und Schreiboperationen verwenden weiterhin Domain-Entität und Form-Modell.

## Explizite Aktualisierung

Der aktive Adapter sendet Read; ordinary Recomposition ändert den Effect-Schlüssel nicht. Beim Verlassen wird der laufende Read abgebrochen. Nach Save oder Cancel wird die Liste erneut aktiv. Das ist auch nach Cancel akzeptabel und hält das Aktualisierungsmodell sichtbar und einfach.

Predictive Back zeigt möglicherweise bereits vorherigen Inhalt. Entscheidend ist die tatsächliche aktive NavigationKey-Identität, nicht dessen bloße Composition. Erst ein erfolgreicher Pop aktiviert die Liste. Ein Gestenabbruch verändert den aktiven Key nicht.

## Keine künstlichen REST-Verzögerungen

Read, Detailabruf, Save und Delete starten ohne delayRead oder delayWrite. Die tatsächliche Laufzeit ergibt sich aus HTTP und der Bildverarbeitung. AppTiming wird nur vom Navigationsdisplay für die Animationsdauer benötigt. Die ViewModels und ihre Koin-Konstruktoraufrufe besitzen keine Timing-Parameter.

Tests halten Fake-Requests mit CompletableDeferred oder awaitCancellation an. Das prüft Loading-, Saving- und Cancellation-Guards an der tatsächlichen Operation statt an einer vorgeschalteten Wartezeit.

## Ergebnisse und Abbruch

Ein leerer Erfolg ist eine gültige Liste. Ein Fehler erhält zuvor geladene ListItems, steht aber als loadFailure im Zustand. Retry führt dieselbe Leseoperation aus. Cancellation ist Kontrollfluss und erzeugt weder loadFailure noch eine Fehler-Snackbar. ensureActive schützt auch vor Fakes oder Bibliotheken, die eine verspätete Antwort trotz Cancellation liefern.

Der LAZY gestartete Job wird zuerst als aktueller Read gespeichert. invokeOnCompletion räumt isLoading auch bei Cancellation vor Coroutine-Start auf. Der Identitätsvergleich verhindert, dass ein alter Abschluss den neuen Loading-Zustand überschreibt. Dies ist lokale UI-Koordination, keine Synchronisationsplattform.

## Der Server führt den fachlichen Bestand

Create, Update und Delete benötigen Netzwerk. Die Liste zeigt das Ergebnis des letzten GET in ihrem UiState. Externe Serveränderungen werden beim nächsten expliziten Abruf sichtbar. Daten können zwischen zwei Abrufen veralten; es gibt keine weitergehende Konsistenzzusage.

## Mehrere HTTP-Anfragen sind keine Transaktion

JSON-Create und Bild-Upload können getrennt gelingen oder fehlschlagen. Die bestehende Kompensation ist best effort. Eine Wiederholung kann nach Teilfehlern weitere fachliche Überlegungen erfordern; diese Bild- und Seed-Pfade werden in AP 6f.2c untersucht. Dieses Arbeitspaket verändert sie nicht.

## Delete-Erfolg und GET-Fehler unterscheiden

Nach erfolgreichem Delete ist die Serveroperation abgeschlossen. Der anschließende Read läuft als eigener Job. Sein Fehler bleibt ein Ladefehler. Retry darf deshalb ausschließlich GET wiederholen und nicht noch einmal löschen.
