# A3_01_Material

[English](readme301.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt ein Formular und eine Liste mit Material 3. Zwei Themen stehen im Mittelpunkt: die wiederverwendbare Eingabekomponente `InputValueString` und eine App in zwei Sprachen. Dazu kommen Validierung und ein Editor, der in Room speichert. Das Projekt baut auf [A2_03_TextField](../A2_03_TextField/readme203_ger.md) und [A2_04_LazyColumn](../A2_04_LazyColumn/readme204_ger.md) auf.

Shared stellt fertige Bausteine bereit: `InputValueString`, `ImageRenderer` und `resultOf`.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt werden einfache Layouts, `LazyColumn`, State Hoisting, `StateFlow` und Intents.

## Lernziele

- Sie können einen Screen mit `Scaffold`, `TopAppBar`, FAB, `Card` und Buttons aufbauen.
- Sie können aus einem `OutlinedTextField` eine wiederverwendbare Komponente entwickeln.
- Sie können Texte einer App in Deutsch und Englisch bereitstellen.
- Sie können Farben und Textstile über `MaterialTheme` abfragen.
- Sie können Eingaben am Feld und vor dem Speichern mit denselben Regeln prüfen.
- Sie können den Weg vom Intent bis zum neuen UiState verfolgen.
- Sie können Formularwerte von einer gültigen Person unterscheiden.

## Vom OutlinedTextField zu InputValueString

Die Komponente entsteht in Schritten:

| Schritt | Ergänzung | Wozu? |
| --- | --- | --- |
| 1 | `value`, `onValueChange` | Der Text kommt von außen. Das Feld meldet nur Änderungen |
| 2 | `label`, `leadingIcon` | Der Nutzer erkennt das Feld |
| 3 | `keyboardType`, `imeAction` | Die Tastatur passt zur Eingabe |
| 4 | Fokussteuerung | Next springt zum nächsten Feld, Done beendet die Eingabe |
| 5 | `validate` | Das Feld zeigt eine Fehlermeldung |

`PersonScreen` verwendet die Komponente viermal:

| Feld | Prüfung | Tastatur | Aktion |
| --- | --- | --- | --- |
| Vorname | 2 bis 50 Zeichen | `Text` | `Next` |
| Nachname | 2 bis 50 Zeichen | `Text` | `Next` |
| E-Mail | Optional, gültige Adresse | `Email` | `Next` |
| Telefon | Optional, 6 bis 15 Ziffern | `Phone` | `Done` |

Zwei Arten von Zustand sind beteiligt:

| Zustand | Ort | Beispiel |
| --- | --- | --- |
| Eingabewert | `PersonForm` im ViewModel | `firstName` |
| Darstellung | Lokal in `InputValueString` | Ist die Fehlermeldung sichtbar? |

Die Meldung erscheint, wenn das Feld den Fokus verliert oder der Nutzer Next oder Done drückt. Beim Tippen verschwindet sie wieder.

## Zwei Sprachen

| Datei | Sprache |
| --- | --- |
| [values/strings.xml](src/main/res/values/strings.xml) | Englisch, zugleich der Standard |
| [values-de-rDE/strings.xml](src/main/res/values-de-rDE/strings.xml) | Deutsch |

Beide Dateien enthalten dieselben Namen. Android wählt die Datei nach der Sprache des Geräts. Der Code verwendet nur den Namen:

| Ort | Zugriff |
| --- | --- |
| Composable | `stringResource(R.string.firstname)` |
| `PersonValidator` | `context.getString(R.string.error_email)` |
| ViewModel | `_strings.getString(R.string.error_person_load)` über `IStringProvider` |

`InputValueString` erhält die fertige Beschriftung. Die Komponente kennt die Sprache nicht.

## Theme

`AppTheme` wählt ein `ColorScheme`: ab Android 12 passend zum Hintergrundbild, sonst hell oder dunkel. Die Composables fragen nach Aufgaben wie `surface` oder `bodyLarge`, nicht nach festen Werten.

## Der Weg der Daten

`PersonScreen` → Intent → `PersonViewModel` → `PersonUiState` → `PersonAdapter` → `PersonScreen`

Die Liste arbeitet genauso. Dort ändert Room den Zustand: Nach jedem Schreiben sendet der Flow eine neue Liste.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainActivity` | Zeigt Editor oder Liste |
| `AppTheme` | Legt Farben und Textstile fest |
| `PersonAdapter`, `PersonScreen` | Zeigen den Editor |
| `PersonViewModel` | Steuert Laden, Eingabe, Save und Cancel |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Zeigen die Liste |
| `PeopleViewModel` | Beobachtet die Liste und löscht |
| `PersonForm` | Hält die Eingaben, auch unfertige |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `PersonRepository` | Beobachtet die Liste, lädt und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |

Die Bilder sind feste Beispielbilder.

## Einen Screen auswählen

Die App hat noch keine Navigation. Den Screen wählen Sie in `MainActivity`:

| Einstellung | Ergebnis |
| --- | --- |
| `DETAIL = false` (voreingestellt) | Liste |
| `DETAIL = true`, `parametersOf("01000000-…")` | Vorhandene Person ändern |
| `DETAIL = true`, `parametersOf(null)` statt der ID | Neue Person anlegen |

`DETAIL` steht im `companion object` von `MainActivity`.

Ein Klick auf eine Karte und der FAB haben deshalb noch keine Wirkung. Das ändert sich in A3_03.

## Drei Personenmodelle

| Modell | Ort | Aufgabe | E-Mail und Telefon |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Eingaben während des Tippens | `String`, leer statt `null` |
| `Person` | Domain, auch in der Liste | Geprüfter Datensatz | `String?`, `null` heißt: nicht angegeben |
| `PersonDto` (PeopleData) | Room | Zeile der Tabelle | `String?` |

Beim Laden wird aus `Person` ein `PersonForm`. Save geht den umgekehrten Weg.

## Editor

| Modus | Bedeutung | Erlaubte Aktionen |
| --- | --- | --- |
| `Loading` | Die Person wird geladen | Keine |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Retry, Cancel |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `Saving` | Room speichert die Person | Keine |

`allows()` prüft diese Regeln an einer Stelle. Bei `LoadFailed` zeigt der Screen nur den Button für Retry. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Save** läuft in vier Schritten:

| Schritt | Funktion | Beispiel |
| --- | --- | --- |
| Aufbereiten | `normalized()` | `" Anna Lena "` wird zu `"Anna Lena"` |
| Prüfen | `validatePerson()` | Die E-Mail `abc` ist ungültig |
| Umwandeln | `toPerson()` | Ein leeres Telefon wird zu `null` |
| Schreiben | `create()` oder `update()` | Room speichert die Person |

Beim Tippen bleibt jeder Text unverändert. Nur so lassen sich `Anna Lena` und `0511 123` eingeben.

Der Editor bleibt nach Save geöffnet:

| Ergebnis | Formular danach |
| --- | --- |
| Neue Person gespeichert | Leer, mit neuer ID für die nächste Person |
| Vorhandene Person gespeichert | Die gespeicherten Werte |
| Eingabe ungültig oder Schreiben gescheitert | Die aufbereiteten Eingaben |

Ein neues Formular hat eine neue ID. Daran hängt `PersonScreen` zwei Dinge. `key(form.id)` erzeugt die Eingabefelder neu. Ihr lokaler Zustand (Fokus gehabt, Meldung sichtbar) beginnt dann von vorn. `LaunchedEffect(form.id)` nimmt den Fokus weg und schließt die Tastatur. Ohne beides stünde nach Save der Cursor noch im letzten Feld, und beim leeren Vornamen erschiene „Vorname ist zu kurz.“ Das ViewModel kann das nicht verhindern, denn Fokus und Sichtbarkeit der Meldung sind UI-Zustand.

**Cancel** verwirft die Eingaben, ohne in Room zu schreiben. Bei einer neuen Person erscheint ein leeres Formular mit neuer ID. Bei einer vorhandenen Person lädt der Editor die gespeicherten Daten erneut.

Der Pfeil in der TopAppBar speichert ebenfalls.

## Bewusst akzeptierte Einschränkungen

- **Meldungen stehen nur im Log.** Die App zeigt nicht an, ob Speichern oder Löschen gelungen ist. Das ändert sich in A3_02.
- **Save kann still abgelehnt werden.** Hat das fehlerhafte Feld noch den Fokus, ist seine Meldung noch nicht sichtbar.
- **Es gibt noch keine Navigation.** Liste und Editor sind nicht verbunden.
- **Der Löschbutton löscht sofort,** ohne Rückfrage.
- **Bilddateien bleiben liegen,** wenn Sie eine Person löschen.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Formular und Person umwandeln, Validierung, Eingabe von Doppelnamen, Save, Laden |
| Gerätetest | Anlegen, ungültige E-Mail, Cancel, Löschen in der Liste, kein Fokus und keine Meldung nach Save einer neuen Person |
| `validation`-Pakete | Aufbereiten der Eingaben, zwei neue Personen nacheinander, Fehler beim Laden und Speichern, Retry, gesperrte Aktionen, Liste, Repository |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

`PersonViewModelTest` prüft das ViewModel ohne UI. `MaterialCourseTest` bedient die Oberfläche auf dem Gerät.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Geben Sie `A` als Vornamen ein und drücken Sie Next. Wann erscheint die Meldung, und wann verschwindet sie?
2. Vergleichen Sie die vier Verwendungen von `InputValueString` in `PersonScreen`. Was unterscheidet sie?
3. Entwickeln Sie `InputValueString` aus einem `OutlinedTextField` selbst. Folgen Sie den fünf Schritten oben.
4. Stellen Sie das Gerät auf Englisch um. Verfolgen Sie eine Beschriftung und eine Fehlermeldung bis zu beiden Dateien.
5. Aktivieren Sie den dunklen Modus. Welche Farben ändern sich ohne eine Änderung am Code?
6. Geben Sie ` Anna Lena ` mit Leerzeichen am Rand ein und speichern Sie. Welcher Schritt von Save entfernt sie?
7. Geben Sie die E-Mail `abc` ein und speichern Sie. Warum reicht ein aktiver Button für Save als Prüfung nicht aus?
8. Öffnen Sie eine vorhandene Person, ändern Sie den Namen und drücken Sie Cancel. Woher kommt der alte Name?
9. Zeigen Sie die Liste und löschen Sie eine Person. Verfolgen Sie den Klick von `PersonCard` bis zur neuen Liste.
10. Entfernen Sie in `PersonScreen` testweise `key(form.id)`. Legen Sie eine Person an und speichern Sie, während der Cursor im Nachnamen steht. Was zeigt das Vornamenfeld?

## Weiter mit A3_02

[A3_02_EffectHandling](../A3_02_EffectHandling/readme302_ger.md) zeigt Erfolg und Fehler als Snackbar. Dafür erhält das ViewModel einen zweiten Ausgang: Effects.
