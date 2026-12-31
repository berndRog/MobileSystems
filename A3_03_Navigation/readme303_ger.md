# A3_03_Navigation

[English](readme303.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt verbindet Personenliste und Editor mit Navigation 3. Ein Klick auf eine Karte öffnet die Person, der FAB ein leeres Formular. Save und Cancel führen zurück zur Liste. Es baut auf [A3_02_EffectHandling](../A3_02_EffectHandling/readme302_ger.md) auf.

Shared stellt fertige Infrastruktur bereit: Backstack, Navigator und Anzeige der Navigation, Effect-Versand und `resultOf`.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt werden `LazyColumn`, State Hoisting, MVI mit UiState und Effects sowie Snackbar.

## Lernziele

- Sie können Navigationsziele als serialisierbare Keys beschreiben.
- Sie können mit einem `entryProvider` jedem Key einen Adapter zuordnen.
- Sie können einen Klick vom Screen bis zur Änderung des Backstacks verfolgen.
- Sie können fachliche Effects mit der technischen Navigation verbinden.
- Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
- Sie können aus einem `EditorMode` ableiten, welche Aktionen erlaubt sind.
- Sie können Formularwerte von einer gültigen Person unterscheiden.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `NavigationKeys` | Beschreibt die Ziele `PeopleKey` und `PersonKey` |
| `AppNavigation` | Verbindet Keys, ViewModels, Adapter und Snackbar |
| `SingleNavigationState` (Shared) | Hält den Backstack |
| `SingleNavigator` (Shared) | Ändert den Backstack |
| `SingleNavDisplay` (Shared) | Zeigt den obersten Entry und die Animationen |
| `PeopleScreen` | Zeigt Ladeanzeige, Fehler oder Liste und meldet Klicks über Callbacks |
| `PersonCard` | Zeigt eine Person mit Löschbutton |
| `PeopleAdapter` | Macht aus Callbacks Intents und gibt Effects weiter |
| `PeopleViewModel` | Beobachtet die Liste, meldet Navigation und löscht |
| `PersonAdapter`, `PersonScreen` | Zeigen den Editor |
| `PersonViewModel` | Steuert Laden, Eingabe, Save und Cancel |
| `PersonForm` | Hält die Eingaben, auch unfertige |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `PersonRepository` | Beobachtet die Liste, lädt und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |

Die Bilder sind feste Beispielbilder.

## Keys und Backstack

| Key | Ziel | Parameter |
| --- | --- | --- |
| `PeopleKey` | Liste, unterster Key | keine |
| `PersonKey` | Editor | `personId`: `null` für eine neue Person |

Der Backstack ist eine Liste von Keys. Der oberste Key bestimmt, was zu sehen ist.

| Ereignis | Backstack danach |
| --- | --- |
| App startet | `[PeopleKey]` |
| Klick auf eine Karte | `[PeopleKey, PersonKey("…")]` |
| Save oder Cancel | `[PeopleKey]` |

`PersonKey` enthält zusätzlich eine `entryId`. Sie unterscheidet zwei Visits derselben Person. Beide Keys sind serialisierbar. Android kann den Backstack dadurch sichern und wiederherstellen.

## Der Weg zum Editor und zurück

**Hin:** `PersonCard` → `Update(personId)` → `PeopleViewModel` → Effect `NavigateTo(personId)` → `PeopleAdapter` → `AppNavigation` → `navigateTo(…)`

**Zurück:** `PersonViewModel` → Effect `Saved` oder `Cancelled` → `PersonAdapter` → `AppNavigation` → `navigateBack(…)`

Das ViewModel meldet nur, was geschehen soll. Es kennt weder Backstack noch Navigator. Nur `AppNavigation` ruft den Navigator auf.

Jeder Aufruf nennt mit `from` seinen Absender. Der Navigator führt ihn nur aus, wenn dieser Visit noch aktiv ist. Ein Doppelklick öffnet deshalb nur einen Editor.

## Lebensdauer der ViewModels

| ViewModel | Erzeugt in | Lebt |
| --- | --- | --- |
| `PeopleViewModel` | `AppNavigation`, oberhalb der Entries | während aller Editor-Visits weiter |
| `PersonViewModel` | Entry von `PersonKey` | bis der Entry entfernt ist |

Jeder Visit erhält ein neues `PersonViewModel`. Alte Eingaben tauchen deshalb nie wieder auf.

Auch `SnackbarHostState` liegt oberhalb der Entries. Die Meldung „gespeichert“ bleibt so beim Wechsel zur Liste erhalten.

## Drei Personenmodelle

| Modell | Ort | Aufgabe | E-Mail und Telefon |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Eingaben während des Tippens | `String`, leer statt `null` |
| `Person` | Domain, auch in der Liste | Geprüfter Datensatz | `String?`, `null` heißt: nicht angegeben |
| `PersonDto` (PeopleData) | Room | Zeile der Tabelle | `String?` |

Beim Laden wird aus `Person` ein `PersonForm`. Save geht den umgekehrten Weg. Beim Tippen bleibt jeder Text unverändert. Nur so lassen sich `Anna Lena` und `0511 123` eingeben. Leerzeichen am Rand entfernt erst Save.

## Editor

| Modus | Bedeutung | Erlaubte Aktionen |
| --- | --- | --- |
| `Loading` | Die Person wird geladen | Cancel |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Cancel, bei `Failed` auch Retry |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `Saving` | Room speichert die Person | Keine |

`allows()` prüft diese Regeln an einer Stelle. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Save:** Formular aufbereiten → prüfen → in `Person` umwandeln → Repository → DAO. Nach einem Erfolg sendet das ViewModel `Saved`. Bei einem Fehler bleiben die Eingaben erhalten.

**Cancel:** Das ViewModel sendet `Cancelled`. Room bleibt unverändert. System Back übernimmt NavDisplay mit Vorschau und `PopReason.CANCEL`. Nur während `Saving` fängt der Adapter Back ab und verwirft es.

Der Pfeil in der TopAppBar speichert. Nach einem Ladefehler bricht er ab.

## Effects und Navigation

| Effect | `AppNavigation` |
| --- | --- |
| `NavigateTo(personId)` | Öffnet den Editor, ohne ID für eine neue Person |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, danach Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

Die Übergänge laufen absichtlich in Zeitlupe: `Globals.animationDuration` steht auf 5000 ms. So lassen sich die Animationen und die Vorschau der Back-Geste gut verfolgen. Spätere Projekte verwenden kürzere Werte.

Warum der Backstack in Shared liegt, erklären die [Folien zur Navigation](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md).

## Bewusst akzeptierte Einschränkungen

- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet. Der Backstack wird wiederhergestellt, das Formular nicht.
- **Der Löschbutton löscht sofort,** ohne Rückfrage.
- **Bilddateien bleiben liegen,** wenn Sie eine Person löschen.
- **Ein Update ohne Treffer fällt nicht auf.** Das DAO aus PeopleData meldet nicht, wie viele Zeilen es geändert hat.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Create und Cancel mit Rückkehr zur Liste, Liste, Laden, Formular und Person umwandeln |
| `validation`-Pakete | Aufbereiten der Eingaben, Fehlerfälle beim Laden, Speichern und Löschen, Cancellation, Retry, System Back, Predictive Back, späte Callbacks alter Visits, State Restoration |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

`NavigationCourseTest` prüft Create und Cancel in der ganzen App. Die Technik von Backstack und Navigator prüft Shared.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Öffnen Sie eine Person und kehren Sie zurück. Verfolgen Sie den Backstack in Logcat.
2. Verfolgen Sie einen Klick von `PersonCard` bis `navigateTo`. Wer kennt den Backstack, und wer nicht?
3. Vergleichen Sie FAB und Kartenklick. Worin unterscheiden sich die beiden Werte von `PersonKey`?
4. Vergleichen Sie Save, Cancel und System Back. Wer löst jeweils den Rücksprung aus, und welcher `PopReason` gehört dazu?
5. Ziehen Sie im Editor die Back-Geste langsam und brechen Sie sie ab. Was zeigt die Vorschau, und ändert sich der Backstack?
6. Öffnen Sie dieselbe Person zweimal nacheinander. Wozu dient die `entryId`?
7. Verschieben Sie `koinViewModel<PeopleViewModel>()` gedanklich in den Entry. Was ändert sich?
8. Lassen Sie einen Save scheitern. Warum bleibt der Editor offen?
9. Geben Sie `Anna Lena` ein. Wann entsteht aus dem `PersonForm` eine `Person`?
10. Lesen Sie `NavigationCourseTest`. Welche Schritte eines Nutzers bildet der Test nach?

## Weiter mit A3_04

[A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304_ger.md) ersetzt Kartenklick und Löschbutton durch Wischgesten. Vor dem Löschen fragt die App dort nach.
