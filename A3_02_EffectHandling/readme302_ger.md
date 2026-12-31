# A3_02_EffectHandling

[English](readme302.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt, wie ein ViewModel einmalige Ereignisse an die UI meldet. „Ada Lovelace wurde gespeichert“ soll genau einmal erscheinen. Dafür gibt es Effects. Sie ergänzen den UiState aus [A3_01_Material](../A3_01_Material/readme301_ger.md).

Shared stellt fertige Infrastruktur bereit: `EffectDelegate`, `EffectDispatcher`, `EffectHandler`, `SnackbarController` und `resultOf`.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt werden State Hoisting, `StateFlow`, Intents sowie die Trennung von Adapter und Screen.

## Lernziele

- Sie können zwischen UiState und Effect wählen.
- Sie können Effects in einem sealed interface modellieren.
- Sie können einen Effect vom ViewModel bis zur Snackbar verfolgen.
- Sie können Ladefehler und Aktionsfehler verschieden behandeln.
- Sie können `showError` und `launchShowError` unterscheiden.
- Sie können aus einem `EditorMode` ableiten, welche Aktionen erlaubt sind.
- Sie können Formularwerte von einer gültigen Person unterscheiden.

## UiState oder Effect?

| Frage | UiState | Effect |
| --- | --- | --- |
| Wie lange gilt die Information? | Bis sich der Zustand ändert | Genau einmal |
| Was geschieht nach einer Drehung? | Er wird wieder angezeigt | Er wird nicht wiederholt |
| Technik | `StateFlow` | `Channel` als Flow |
| Beispiele | Formular, Liste, Modus, Ladefehler | „gespeichert“, „Löschen gescheitert“ |

Zwei Fehler werden deshalb verschieden behandelt:

| Fehler | Ort | Grund |
| --- | --- | --- |
| Laden gescheitert | UiState, mit Button für Retry | Er gilt, bis ein neuer Versuch gelingt |
| Speichern oder Löschen gescheitert | Effect, als Snackbar | Er gehört zu einer einzelnen Aktion |

## Der Weg eines Effects

`PersonViewModel` → `EffectDispatcher` → `EffectDelegate` → `EffectHandler` im `PersonAdapter` → `onMessage` → `SnackbarController` → Snackbar

| Baustein (Shared) | Aufgabe |
| --- | --- |
| `EffectDispatcher` | Löst String-Ressourcen auf, schreibt Fehler ins Log, sendet den Effect |
| `EffectDelegate` | Hält den Channel. Er speichert Effects, bis die UI sie abholt |
| `EffectHandler` | Sammelt die Effects in der UI |
| `SnackbarController` | Startet die Coroutine für die Anzeige |

Das ViewModel sagt, was geschehen soll. Es kennt keine Snackbar.

Es gibt zwei Arten zu senden:

| Funktion | Verwendung |
| --- | --- |
| `showError`, `showMessage` | In einer laufenden Coroutine, zum Beispiel nach dem Speichern |
| `launchShowError` | In einer gewöhnlichen Funktion, zum Beispiel nach der Prüfung der Eingaben |

Ein Effect geht immer nur an einen Empfänger. Deshalb sammelt genau ein Adapter die Effects eines ViewModels.

## Interface Delegation mit by

```kotlin
class PersonViewModel(
   …
   effectDelegate: EffectDelegate<PersonEffect>,
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate
```

`IEffectSource` verlangt die Property `effects`. Mit `by` liefert sie der Delegate. Das ViewModel braucht dafür keinen eigenen Code.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainActivity` | Zeigt Liste oder Editor und verbindet die Snackbar |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Zeigen die Liste |
| `PeopleViewModel` | Beobachtet die Liste und löscht |
| `PersonAdapter`, `PersonScreen` | Zeigen den Editor |
| `PersonViewModel` | Steuert Laden, Eingabe, Save und Cancel |
| `PersonEffect`, `PeopleEffect` | Beschreiben die Meldungen eines Features |
| `PersonForm` | Hält die Eingaben, auch unfertige |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `PersonRepository` | Beobachtet die Liste, lädt und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |

Die Bilder sind feste Beispielbilder.

## Einen Screen auswählen

Die App hat noch keine Navigation. Den Screen wählen Sie in `MainActivity`:

| Einstellung | Ergebnis |
| --- | --- |
| `DETAIL = false` | Liste |
| `DETAIL = true` (voreingestellt), `parametersOf("01000000-…")` | Vorhandene Person ändern |
| `DETAIL = true`, `parametersOf(null)` statt der ID | Neue Person anlegen |

`DETAIL` steht im `companion object` von `MainActivity`.

Ein Klick auf eine Karte und der FAB haben deshalb noch keine Wirkung. Das ändert sich in A3_03.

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
| `Loading` | Die Person wird geladen | Keine |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Retry, Cancel |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `Saving` | Room speichert die Person | Keine |

`allows()` prüft diese Regeln an einer Stelle. Bei `LoadFailed` zeigt der Screen nur den Button für Retry. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Save:** Formular aufbereiten → prüfen → in `Person` umwandeln → Repository → DAO. Danach sendet das ViewModel `ShowMessage` oder `ShowError`. Der Editor bleibt geöffnet:

| Ergebnis | Formular danach |
| --- | --- |
| Neue Person gespeichert | Leer, mit neuer ID für die nächste Person |
| Vorhandene Person gespeichert | Unverändert |
| Fehler | Unverändert |

Ein neues Formular hat eine neue ID. Daran hängt `PersonScreen` zwei Dinge. `key(form.id)` erzeugt die Eingabefelder neu. Ihr lokaler Zustand (Fokus gehabt, Meldung sichtbar) beginnt dann von vorn. `LaunchedEffect(form.id)` nimmt den Fokus weg und schließt die Tastatur. Ohne beides stünde nach Save der Cursor noch im letzten Feld, und beim leeren Vornamen erschiene „Vorname ist zu kurz.“ Das ViewModel kann das nicht verhindern, denn Fokus und Sichtbarkeit der Meldung sind UI-Zustand.

**Cancel** verwirft die Eingaben, ohne in Room zu schreiben. Bei einer neuen Person erscheint ein leeres Formular mit neuer ID. Bei einer vorhandenen Person lädt der Editor die gespeicherten Daten erneut. Während Loading und Saving ist Cancel gesperrt.

Der Pfeil in der TopAppBar speichert ebenfalls.

## Bewusst akzeptierte Einschränkungen

- **Es gibt noch keine Navigation.** Liste und Editor sind nicht verbunden.
- **Der Löschbutton löscht sofort,** ohne Rückfrage.
- **Bilddateien bleiben liegen,** wenn Sie eine Person löschen.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Erfolgsmeldung, zwei neue Personen nacheinander, Liste, Formular und Person umwandeln, Snackbar auf dem Gerät, kein Fokus und keine Meldung nach Save einer neuen Person |
| `validation`-Pakete | Aufbereiten der Eingaben, Fehler beim Laden, Speichern und Löschen, Retry, gesperrte Aktionen, Cancellation |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

`PersonEffectCourseTest` prüft die Effects des ViewModels ohne UI. `PersonSnackbarTest` prüft den ganzen Weg bis zur sichtbaren Snackbar.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Ändern Sie eine Person und speichern Sie. Verfolgen Sie `ShowMessage` vom ViewModel bis zur Snackbar.
2. Drehen Sie das Gerät nach dem Speichern. Was bleibt sichtbar, und was erscheint nicht noch einmal?
3. Leeren Sie den Nachnamen und speichern Sie. Warum verwendet das ViewModel hier `launchShowError`?
4. Ändern Sie die ID in `MainActivity` auf einen unbekannten Wert. Warum ist dieser Fehler kein Effect?
5. Zeigen Sie die Liste und löschen Sie eine Person. Welche zwei Ausgänge des ViewModels sehen Sie?
6. Verschieben Sie die Erfolgsmeldung gedanklich in den UiState. Welches Problem entsteht?
7. Ergänzen Sie einen eigenen Effect. Wo meldet der Compiler einen fehlenden Fall?
8. Geben Sie `Anna Lena` ein. Wann entsteht aus dem `PersonForm` eine `Person`?
9. Lesen Sie `PersonEffectCourseTest`. Wie empfängt der Test einen Effect?
10. Warum hängen `key` und `LaunchedEffect` in `PersonScreen` an `form.id` und nicht an `form.firstName`?

## Weiter mit A3_03

[A3_03_Navigation](../A3_03_Navigation/readme303_ger.md) verbindet Liste und Editor. Das ViewModel meldet auch den Wechsel des Screens als Effect.
