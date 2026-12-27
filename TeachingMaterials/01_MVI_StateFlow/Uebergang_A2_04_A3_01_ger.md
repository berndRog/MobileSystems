# Von A2_04 nach A3_01: Was sich an UiState, Intents und Formular ändert

Kapitel 2 endet mit **A2_04_LazyColumn**. Kapitel 3 beginnt mit **A3_01_Material**. Beide Apps verwalten Personen nach dem MVI-Muster. Das Muster bleibt gleich:

```
Screen ──Intent──▶ ViewModel ──UiState──▶ Screen
```

Was sich ändert, sind die Daten, die zwischen Screen und ViewModel fließen. Dieses Dokument zeigt jede Änderung mit dem Code von vorher und nachher. Zu jeder Änderung steht, **warum** sie nötig ist.

## Warum überhaupt etwas ändern?

A2_04 kann nur eines: eine neue Person mit Vor- und Nachname anlegen. A3_01 kann mehr:

| A2_04 | A3_01 |
|---|---|
| Vorname, Nachname | zusätzlich E-Mail, Telefon, Bild |
| nur neue Personen anlegen (Create) | auch vorhandene Personen ändern (Update) |
| Formular startet immer leer | Formular lädt eine vorhandene Person aus Room |
| Fehler stehen nur im Log | Ladefehler sieht man im Screen, mit Button „Erneut versuchen“ |
| keine Prüfung der Eingaben | PersonValidator prüft die Eingaben |

Fast jede Änderung unten folgt aus einer Zeile dieser Tabelle.

---

## 1. Person (Domain)

**A2_04**

```kotlin
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val id: String = newUuid(),
)
```

**A3_01**

```kotlin
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val email: String? = "",
   val phone: String? = "",
   val imagePath: String? = null,
   val id: String = newUuid(),
)
```

**Warum?** Eine Person hat jetzt Kontaktdaten und ein Bild. E-Mail und Telefon sind **optional**. In der Domain bedeutet „nicht angegeben“: `null`.

---

## 2. PersonForm: das Formular

**A2_04**

```kotlin
data class PersonForm(
   val firstName: String = "",
   val lastName: String = "",
) {
   fun toPerson(): Person = Person(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
   )
}
```

**A3_01**

```kotlin
@Immutable
data class PersonForm(
   val id: String = newUuid(),
   val firstName: String = "",
   val lastName: String = "",
   val email: String = "",
   val phone: String = "",
   val imagePath: String? = null,
)
```

**Was ist neu?**

| Änderung | Warum? |
|---|---|
| `id` | Beim Update muss das Formular wissen, **welche** Person es bearbeitet. Beim Create bekommt jedes neue Formular eine neue ID. Die neue ID setzt im Screen auch Fokus und Fehleranzeige zurück. |
| `email`, `phone` | Neue Eingabefelder. Sie sind `String`, **nicht** `String?`. Ein `TextField` braucht immer einen Text, auch wenn er leer ist. |
| `imagePath` | Das Bild der Person. Es wird nicht eingetippt, deshalb bleibt es `String?`. |
| `@Immutable` | Compose darf sich darauf verlassen, dass sich ein `PersonForm`-Objekt nie ändert. Änderungen erzeugen mit `copy()` ein neues Objekt. |
| `toPerson()` ist weg | Die Umwandlung ist größer geworden. Sie steht jetzt in einer eigenen Datei, siehe Abschnitt 6. |

**Merksatz:** `PersonForm` hält die Eingabe so, wie sie getippt wurde. Sie darf unfertig oder fehlerhaft sein. `Person` muss gültig sein.

---

## 3. PersonUiState: was der Editor anzeigt

**A2_04**

```kotlin
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
)
```

**A3_01**

```kotlin
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   val loadFailure: PersonLoadFailure? = null,
)
```

| Neues Feld | Warum? |
|---|---|
| `isNew` | Derselbe Editor dient für Create und Update. Beim Speichern entscheidet `isNew`, ob `repository.create()` oder `repository.update()` aufgerufen wird. |
| `mode` | Der Editor kann jetzt laden, speichern oder einen Fehler zeigen. `mode` sagt, in welchem Zustand er gerade ist. Siehe Abschnitt 4. |
| `loadFailure` | Wenn das Laden scheitert, steht hier die Meldung für den Screen. Sonst ist der Wert `null`. |

---

## 4. EditorMode: neu in A3_01

```kotlin
enum class EditorMode {
   Loading,     // Person wird aus Room geladen
   LoadFailed,  // Laden ist gescheitert
   Ready,       // Formular kann bearbeitet werden
   Saving,      // Person wird gespeichert
}
```

**Warum gibt es das?** In A2_04 gab es nichts zu laden, und das Speichern lief unbemerkt im Hintergrund. In A3_01 muss der Screen zeigen, was gerade passiert.

**Warum eine Enum und nicht mehrere Booleans?** Man könnte auch `isLoading`, `isSaving` und `hasLoadError` verwenden. Dann wäre aber auch `isLoading = true` **und** `isSaving = true` möglich. Das ergibt keinen Sinn. Eine Enum hat immer **genau einen** Wert. Unmögliche Kombinationen gibt es dadurch nicht.

So wechselt der Modus:

```
Start mit id ──▶ Loading ──Person gefunden──▶ Ready ──Save──▶ Saving
                   │  ▲                         ▲               │
       Fehler oder │  │ RetryLoad               └──Erfolg oder──┘
     nicht gefunden│  │ oder Cancel                Fehler
                   ▼  │
                 LoadFailed

Start ohne id ──▶ Ready
```

Der Modus steuert zwei Dinge:

| Modus | Screen zeigt | ViewModel nimmt an |
|---|---|---|
| `Loading` | Fortschrittsanzeige | nichts |
| `LoadFailed` | Fehlermeldung, Button „Erneut versuchen“ | `RetryLoad`, `Cancel` |
| `Ready` | Formular, Buttons aktiv | Eingaben, `Save`, `Cancel` |
| `Saving` | Formular mit Overlay, Buttons gesperrt | nichts |

Das ViewModel prüft jeden Intent zuerst mit `allows()`. Ein doppelter Klick auf „Speichern“ wird deshalb ignoriert, auch wenn der Button noch sichtbar war.

---

## 5. PersonLoadFailure: neu in A3_01

```kotlin
sealed interface PersonLoadFailure {
   val message: String
   data class NotFound(override val message: String) : PersonLoadFailure
   data class Failed(override val message: String) : PersonLoadFailure
}
```

**Warum?** Beim Laden einer Person können zwei verschiedene Dinge schiefgehen:

| Fall | Bedeutung |
|---|---|
| `NotFound` | Room kennt die ID nicht. Die Person wurde z. B. inzwischen gelöscht. |
| `Failed` | Das Lesen selbst ist gescheitert, z. B. wegen eines Datenbankfehlers. |

Ein `sealed interface` legt fest, dass es genau diese beiden Fälle gibt. Ein `when` über `PersonLoadFailure` muss beide Fälle behandeln. Der Compiler prüft das. Beide Fälle tragen eine `message`, die der Screen direkt anzeigt.

---

## 6. PersonInputMapping: neu in A3_01

Diese Datei übersetzt zwischen Formular und Domain.

```
            toPersonForm()              normalized()           toPerson()
Person ──────────────────▶ PersonForm ──────────────▶ PersonForm ──────────▶ Person
(aus Room)                 (Eingabe)                  (aufbereitet)          (geprüft)
   null  ──▶ ""                                                        "" ──▶ null
```

```kotlin
// Room → Formular: null wird zu "", weil ein TextField einen Text braucht.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id, firstName = firstName, lastName = lastName,
   email = email.orEmpty(), phone = phone.orEmpty(), imagePath = imagePath,
)

// Beim Save: Leerzeichen am Rand entfernen, E-Mail und Telefon bereinigen.
fun PersonForm.normalized(): PersonForm = copy(
   firstName = firstName.trim(),
   lastName = lastName.trim(),
   email = sanitizeEmailInput(email.trim()),
   phone = sanitizePhoneInput(phone.trim()),
)

// Nach der Validierung: Formular → Person. "" wird zu null.
fun PersonForm.toPerson(): Person = Person(
   id = id, firstName = firstName, lastName = lastName,
   email = email.toNullableInput(), phone = phone.toNullableInput(),
   imagePath = imagePath,
)

fun String.toNullableInput(): String? = trim().takeUnless(String::isEmpty)
```

**Warum erst beim Save trimmen?** Würde man bei jedem Tastendruck trimmen, könnte man „Anna Lena“ nicht eintippen. Das Leerzeichen nach „Anna“ wäre sofort weg. In A2_04 war das schon so gelöst. In A3_01 kommen nur E-Mail und Telefon dazu.

**Ablauf beim Speichern in A3_01:**

1. `normalized()` bereitet das Formular auf.
2. Der `PersonValidator` prüft es. Bei einem Fehler bricht Save ab.
3. Erst danach macht `toPerson()` daraus eine Person.
4. `create()` oder `update()` speichert sie, je nach `isNew`.

In A2_04 gab es nur Schritt 3 und 4. Es gab keine Prüfung und kein Update.

---

## 7. PersonIntent: was der Nutzer im Editor tun kann

**A2_04**

```kotlin
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}
```

**A3_01**

```kotlin
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data class EmailChange(val email: String) : PersonIntent
   data class PhoneChange(val phone: String) : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
   data object RetryLoad : PersonIntent
}
```

| Neu | Warum? |
|---|---|
| `EmailChange`, `PhoneChange` | Für jedes Eingabefeld gibt es einen Intent. |
| `RetryLoad` | Der Button „Erneut versuchen“ nach einem Ladefehler. |

Auch `Cancel` macht jetzt mehr: Bei einer neuen Person leert es das Formular. Bei einer vorhandenen Person lädt es die gespeicherten Werte neu aus Room.

---

## 8. PeopleUiState: was die Liste anzeigt

**A2_04**

```kotlin
@Immutable
data class PeopleUiState(
   val people: List<Person> = emptyList(),
   val isLoading: Boolean = false,
)
```

**A3_01**

```kotlin
@Immutable
data class PeopleUiState(
   val isLoading: Boolean = false,
   val people: List<Person> = emptyList(),
   val loadFailure: String? = null,
)
```

**Warum `loadFailure`?** In A2_04 verschwand bei einem Fehler nur die Ladeanzeige. Der Fehler stand im Log, der Nutzer sah eine leere Liste. In A3_01 zeigt der Screen die Meldung und einen Button „Erneut versuchen“.

Die Liste kommt hier mit einem `String?` aus. Es gibt nur **eine** Art von Fehler, und der Screen braucht nur den Text. Beim Editor gibt es zwei Fälle, deshalb dort das eigene `PersonLoadFailure`.

---

## 9. PeopleIntent: was der Nutzer in der Liste tun kann

**A2_04**

```kotlin
sealed interface PeopleIntent {
   data class OpenDetail(val person: Person) : PeopleIntent
   data class Remove(val person: Person) : PeopleIntent
}
```

**A3_01**

```kotlin
sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
```

| Änderung | Warum? |
|---|---|
| `person: Person` → `personId: String` | Der Intent trägt nur noch die ID. Das ViewModel sucht die aktuelle Person selbst. So arbeitet es nie mit einer veralteten Kopie, die die Liste vor dem Klick hatte. |
| `OpenDetail` → `Detail` | Neuer Name, gleiche Idee: Person zum Bearbeiten öffnen. |
| `Create` neu | Der FloatingActionButton „Neu“ öffnet einen leeren Editor. |
| `RetryLoad` neu | Der Button „Erneut versuchen“ nach einem Ladefehler. |

`Create` und `Detail` haben in A3_01 noch keine Wirkung, weil es noch keine Navigation gibt. Sie kommt in A3_03.

---

## Zusammenfassung

| Typ | A2_04 → A3_01 | Grund in einem Satz |
|---|---|---|
| `Person` | + `email`, `phone`, `imagePath` | Mehr Daten pro Person, optional als `null` |
| `PersonForm` | + `id`, `email`, `phone`, `imagePath`; `toPerson()` ausgelagert | Formular für Create **und** Update |
| `PersonUiState` | + `isNew`, `mode`, `loadFailure` | Editor kann laden, speichern und Fehler zeigen |
| `EditorMode` | neu | Genau ein Zustand statt mehrerer Booleans |
| `PersonLoadFailure` | neu | Zwei Fehlerfälle beim Laden: nicht gefunden oder Lesefehler |
| `PersonInputMapping` | neu | Übersetzt zwischen Formular (`""`) und Domain (`null`) |
| `PersonIntent` | + `EmailChange`, `PhoneChange`, `RetryLoad` | Neue Felder und Retry |
| `PeopleUiState` | + `loadFailure` | Ladefehler im Screen sichtbar |
| `PeopleIntent` | IDs statt Personen; + `Create`, `RetryLoad` | Aktuelle Daten, Button „Neu“, Retry |

## Wie geht es in Kapitel 3 weiter?

Die Typen des Editors bleiben von A3_01 bis A3_05 gleich. Nur die Liste wächst:

| App | Änderung |
|---|---|
| A3_02 | Meldungen wie „Person gespeichert“ werden zu Effects (`PersonEffect`, `PeopleEffect`). Die UiStates bleiben gleich. |
| A3_04 | `Remove` wird zu `RequestRemove` und `ConfirmRemove`: Löschen mit Rückfrage. |
| A3_05 | `Remove` blendet nur aus. Neu sind `UndoRemove`, `CommitRemove`, `RestoreHandled` und zwei Felder im `PeopleUiState`: Löschen mit Rückgängig. Die Rückfrage aus A3_04 entfällt. |

## Fragen zur Selbstkontrolle

1. Warum ist `email` in `PersonForm` ein `String`, in `Person` aber ein `String?`?
2. Welche sinnlose Kombination verhindert `EditorMode`, die mit `isLoading` und `isSaving` möglich wäre?
3. Warum trägt `PeopleIntent.Remove` nur die ID und nicht die ganze Person?
4. Was passiert bei `Cancel`, wenn eine vorhandene Person bearbeitet wird?
5. Warum ruft Save `toPerson()` erst **nach** der Validierung auf?
