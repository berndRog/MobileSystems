# AP 8b.4b – Didaktische Prüfung der PL-Referenzprojekte

## Ausgangslage und Umfang

Die Prüfung erfolgte auf `develop/teaching` mit HEAD `af234d53`. Technischer Vergleichsstand war `31869ef3`. Der Arbeitsbaum enthielt bereits die angenommenen Kommentaränderungen aus AP 8b.3 und AP 8b.4. Sie bilden den Eintrittsstand dieses Berichts. Maßgeblich waren AGENTS.md und das zentrale technische Glossar. [Sprachliche Prüfung AP 8b.4](LanguageConsolidationValidation8b4_ger.md) · [Technisches Glossar](../00_Architecture/TechnicalGlossary_ger.md)

Die Dateiinventur umfasst `src/main`, `src/test` und `src/androidTest` beider Projekte. Die zweite Lektüre hat insbesondere die Rollen der Schichten, den Datenfluss bis zur Anzeige, die Nebenläufigkeit, die Navigationsverträge und die tatsächlichen Testassertions überprüft. Im zweiten Durchgang wurden unter anderem die Aussagen über Dateilöschung, den Ladezustand paralleler Suchvorgänge und die Steuerung eines Testabbruchs enger am Code formuliert.

## Didaktische Ergänzungen

| Bereich | Vorher | Ergänzung und Lernnutzen |
|---|---|---|
| A5_10 `PersonViewModel` | Erläuterungen zum Editor und zu Effects | Der Lernzielblock verfolgt Eingaben über Intent, `copy` und StateFlow zurück zum Screen. Er verbindet den unidirektionalen Datenfluss mit Coroutine-Lebensdauer, Ladefehlern, Busy- und Closing-Guards sowie der Bildsession. |
| A5_10 `PersonViewModel.save` | Kommentare zu Validierung und Speichern | Drei Schritte erklären den normalisierten Snapshot, die Reservierung des Schreibvorgangs vor einem weiteren Intent und die Meldung mit Pop erst nach erfolgreichem Use Case. |
| A5_10 `PersonViewModel` Bildänderungen | Hinweise auf die aktuellen Bildpfade | Die Kommentare erklären den Ausgangspunkt aus dem geladenen Bild, die Bedeutung von `null` und einer leeren Auswahl sowie den Bereinigungsversuch bei einem abgewiesenen Kameraergebnis. |
| A5_10 `PeopleViewModel` und `PeopleIntent` | Einzelabruf und Abbruch beschrieben | Job-Identität und Completion-Callback erklären, weshalb ein alter Abruf den Ladezustand eines neueren Abrufs nicht abschaltet. Die Lebensdauer des Requests folgt der Aktivierung des Listenziels. |
| A5_10 `PeopleAdapter` | Aufzählung technischer Komponenten | Der Lernzielblock verbindet State Hoisting, Zielaktivierung und Navigation. Er erläutert, wann ein `Read` ausgelöst wird und welche Rolle die erneute Composition dabei spielt. |
| A5_10 `PersonRepository` | JSON- und Bildschritte einzeln beschrieben | Nummerierte Schritte zeigen den Multipart-Check vor Create und die Zuordnung des Uploads zur Server-ID. Update unterscheidet Beibehalten, Löschen und Ersetzen der Bildressource. |
| A5_10 `SeedApi`, `Seed` und Bild-Use-Cases | Bereinigung als abgeschlossen beschrieben | Nach erfolgreicher Übertragung folgt ein Löschversuch für lokale Dateien. Die Darstellung grenzt den Versuch von einer erfolgreichen Löschung ab. Bei Create bleibt die serverseitige Kompensation bestmöglich. |
| A5_10 `appModules` und `PersonUcDelete` | Bindings und Ablauf beschrieben | Die Erläuterungen begründen die gemeinsame Bildsession eines Editors sowie den Einzelabruf anhand der ID vor einer bestätigten Löschung. |
| A5_10 und A5_11 `AppNavigation` | Technische Verdrahtung erläutert | EntryProvider und Callbacks verbinden fachliche Effects mit der jeweiligen Navigationsvariante. Erläutert sind die ursprüngliche Identität einer Snackbar-Aktion und bei A5_11 die Unterscheidung zwischen Owner, Visit und gespeichertem NavKey. |
| A5_11 `NewsViewModel`, `NewsUiState` und `NewsScreen` | Suchablauf und Zustandsfelder beschrieben | Der eingefrorene Suchtext gilt für den einzelnen Request. Ein Ergebnis ersetzt die Treffer und lässt die aktuelle Eingabe bestehen. Überlappende Suchvorgänge können in anderer Reihenfolge enden und verwenden dasselbe Ladeflag. |
| A5_11 `ArticleViewModel` und `ArticlesViewModel` | Effect-Verarbeitung im Vordergrund | Die Lernziele verbinden das Speichern eines Artikels mit dem lokalen Room-Flow, dem Scope des ViewModels und einmaligen Meldungen. |
| Tests | Kontrollierte Aufrufe und Abbrüche | ReadModel-Tests markieren die zweite Serverantwort und das Mapping eines DTO ohne URL. Navigationstests erläutern die geprüfte Recomposition und den Besuch desselben Artikels in beiden Backstacks. Der Abbruchtest benennt das Leeren des ViewModelStore als Ursache für Cancellation. |

### Konkrete Vorher-Nachher-Beispiele

- `PersonViewModel.save` erläuterte, dass die Speicher-Coroutine zuerst die Meldung sendet. Der Kommentar „2. Den Schreibvorgang reservieren, bevor ein weiterer Intent ihn starten kann.“ führt die vorgelagerte Synchronisation ein.
- `NewsViewModel.search` beschrieb die Bereinigung des Suchtexts. „Die Coroutine verwendet den hier erfassten Suchtext, auch wenn der Nutzer weiter tippt.“ verbindet die Kopie der Eingabe mit dem späteren Request.
- `PersonViewModelCoordinationTest` sprach von einem Gate, das der Test freigibt. „`awaitCancellation` hält den Schreibvorgang an, bis der Test den `ViewModelStore` leert.“ benennt den tatsächlichen Auslöser des Abbruchs.

Drei neue KDocs beschreiben erklärungsbedürftige Verträge. `IPersonReadModel` beschreibt einen neuen Abruf pro Aufruf, den leeren Erfolg und Cancellation. `INewsReadModel` beschreibt die angeforderte einzelne Ergebnisseite. `NewsUiState` unterscheidet die aktuelle Eingabe von den zuletzt übernommenen Suchtreffern. Bestehende KDocs wurden unter anderem im Personen-Editor sowie in den Create- und Update-Use-Cases präzisiert. Inline-Kommentare begründen einzelne Entscheidungen. Die Lernzielblöcke führen sie zu Konzepten wie State Hoisting, ViewModel-Lebensdauer und expliziter REST-Aktualisierung zusammen.

## Technische Prüfung

Der Kotlin-Lexer aus dem lokal vorhandenen Kotlin-Compiler `2.4.21` hat jede Kotlin-Datei mit ihrem Eintrittsstand und mit `31869ef3` verglichen. Typ, Reihenfolge und exakter Text aller ausführbaren Tokens stimmen überein. Für die zusätzliche Quelltextprüfung wurden Kommentar-Tokens entfernt. Bei eigenständigen Kommentarzeilen wurde ausschließlich ihre Zeile mit entfernt. Der verbleibende Quelltext einschließlich Whitespace und Zeilenumbrüchen stimmt in beiden Vergleichen exakt überein. Technische Direktiven und auskommentierte Codefragmente wurden bei den Kommentaränderungen erhalten.

| Projekt | Kotlin-Dateien main / test / androidTest | Geänderte Kotlin-Dateien | Kommentar-Tokens vorher → nachher | KDocs vorher → nachher | Unveränderte Code-Tokens | XML-Dateien |
|---|---:|---:|---:|---:|---:|---:|
| A5_10_PeopleRetrofit | 44 / 28 / 4 | 16 | 383 → 399 | 23 → 24 | 47.335 | 9 |
| A5_11_NewsApiRetrofit | 40 / 17 / 5 | 20 | 138 → 152 | 4 → 6 | 25.346 | 9 |
| Gesamt | 84 / 45 / 9 | 36 | 521 → 551 | 27 → 30 | 72.681 | 18 |

Die Tokenzahlen für Kommentare zählen jeweils einen Blockkommentar oder KDoc als einen Token. Zusammengefasste und ersetzte Kommentare wirken sich auf die Differenz aus. Alle 18 XML-Dateien wurden strukturell gelesen und stimmen bytegenau mit beiden Vergleichsständen überein. Sie enthalten keine XML-Kommentare.

Bei der Sprachprüfung blieben englische technische Bezeichner, Ausgaben, Links und auskommentierte Codebeispiele erhalten. Dazu zählen das deaktivierte Typography-Beispiel sowie die deaktivierten DTO- und Testfragmente in A5_11.

## Quellkopien in den Lehrmaterialien

25 vollständige Beispiele wurden anhand ihrer Quelle und ihrer SHA-256-Angabe geprüft. Davon wurden 14 Kopien samt Prüfsumme aktualisiert. Der Quellenindex des Retrofit-Themas verweist auf den vorliegenden Bericht. Frühere Prüfergebnisse bleiben in ihren jeweiligen Berichten. [Navigation 3, 2 Kopien](../03_Navigation3/SharedNavigationCodeExamples.md) · [Retrofit, 8 Kopien](../05_Retrofit/CodeExamples.md) · [Room und Retrofit, 4 Kopien](../11_ArchitectureComparison/RoomVsRetrofit.md) · [Retrofit-Quellenreferenzen](../05_Retrofit/SourceReferences.md)

## Build- und Testprüfung

Am 14.12.2026 wurden die folgenden Aufgaben ausgeführt. Die Testzahlen stammen aus den in der abschließenden Prüfreihe neu geschriebenen XML-Berichten. Die Android-Tests liefen auf dem vorhandenen AVD `Pixel_10`. Beide Test-Tasks wurden mit `--rerun` ausgeführt.

| Befehl | Exit | Laufzeit | Bestanden | Fehler | Skips | Frische XML-Dateien |
|---|---:|---:|---:|---:|---:|---:|
| `./gradlew -p A5_10_PeopleRetrofit :assembleDebug --console=plain` | 0 | 2,1 s | – | 0 | 0 | 0 |
| `./gradlew -p A5_11_NewsApiRetrofit :assembleDebug --console=plain` | 0 | 2,8 s | – | 0 | 0 | 0 |
| `./gradlew -p A5_10_PeopleRetrofit :testDebugUnitTest --rerun --console=plain` | 0 | 5,7 s | 132 | 0 | 0 | 21 |
| `./gradlew -p A5_11_NewsApiRetrofit :testDebugUnitTest --rerun --console=plain` | 0 | 4,9 s | 57 | 0 | 0 | 11 |
| `./gradlew -p A5_10_PeopleRetrofit :connectedDebugAndroidTest --rerun --console=plain` | 0 | 62,6 s | 22 | 0 | 0 | 1 |
| `./gradlew -p A5_11_NewsApiRetrofit :connectedDebugAndroidTest --rerun --console=plain` | 0 | 58,6 s | 17 | 0 | 2 | 1 |

Beide Debug-Build-Prüfungen waren erfolgreich. A5_10s `assembleDebug` war in der letzten Wiederholung `UP-TO-DATE`. Die zuvor ausgeführte Assembly war erfolgreich. Beide Unit- und beide Android-Test-Tasks wurden tatsächlich ausgeführt. Insgesamt bestanden 189 Unit- und 39 Android-Tests. Die beiden erwarteten Skips betreffen `validKey_realResponseIsDeserializedAndMapped` und `invalidKey_http401RetainsCauseAndResolvesLocalizedMessage` in `NewsApiLiveIntegrationTest`. Das Opt-in blieb deaktiviert. Die Summe der sechs Task-Laufzeiten beträgt 136,7 Sekunden.

Beim ersten Versuch meldeten beide Android-Tasks `No connected devices!` und endeten mit Exit-Code 1, bevor Tests gestartet wurden. Nach dem Start von `Pixel_10` liefen beide Gerätetests erfolgreich. Die abschließende Prüfreihe folgte auf die letzten redaktionellen Präzisierungen.

## Abschlusskontrolle

Der Vergleich mit dem Eintrittsstand erfasst 36 Kotlin-Dateien mit Kommentaränderungen, die vier aktualisierten Lehrmaterialien und diesen Bericht. AGENTS.md und Glossar decken die angewandten Konventionen bereits ab. Die Prüfung umfasst `git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` sowie die Prüfsummen der vorbestehenden Änderungen außerhalb des Arbeitspakets. Shared, die übrigen Projekte und historische Prüfberichte blieben gegenüber dem Eintrittsstand unverändert.

Der Stand ist zur fachlichen Abnahme der didaktischen Ergänzungen geeignet. Die beobachtete Nebenläufigkeit der News-Suche ist im Quellcode erläutert. Die Testabnahme bestätigt die im Projekt vorhandenen Testfälle. Der Live-NewsAPI-Vertrag bleibt den optionalen Live-Tests vorbehalten.
