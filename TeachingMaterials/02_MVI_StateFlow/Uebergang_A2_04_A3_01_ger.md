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
   val firstName: String,
   val lastName: String,
   val id: String = newUuid(),
)
```

**A3_01**

```kotlin
data class Person(
   val firstName: String,
   val lastName: String,
   val email: String? = null,
   val phone: String? = null,
   val imagePath: String? = null,
   val id: String = newUuid(),
)
```

**Warum?** Eine Person hat jetzt Kontaktdaten und ein Bild. E-Mail und Telefon sind **optional**. In der Domain bedeutet „nicht angegeben“: `null`. Das ist auch der Default.

**Gleich geblieben:** Vor- und Nachname haben schon in A2_04 keinen Default. Eine Person ohne Namen ist ungültig, deshalb verlangt der Compiler beide Werte. `id` steht hinten, damit `Person("Arne", "Arndt")` auch ohne Parameternamen funktioniert.

---

## 2. PersonForm: das Formular

**A2_04**

```kotlin
data class PersonForm(
   val firstName: String = "",
   val lastName: String = "",
   val id: String = newUuid(),
)
```

**A3_01**

```kotlin
@Immutable
data class PersonForm(
   val firstName: String = "",
   val lastName: String = "",
   val email: String = "",
   val phone: String = "",
   val imagePath: String? = null,
   val id: String = newUuid(),
)
```

**Was ist neu?**

| Änderung | Warum? |
|---|---|
| `email`, `phone` | Neue Eingabefelder. Sie sind `String`, **nicht** `String?`. Ein `TextField` braucht immer einen Text, auch wenn er leer ist. |
| `imagePath` | Das Bild der Person. Es wird nicht eingetippt, deshalb bleibt es `String?`. |
| `@Immutable` | Compose darf sich darauf verlassen, dass sich ein `PersonForm`-Objekt nie ändert. Änderungen erzeugen mit `copy()` ein neues Objekt. |

**Gleich geblieben:** Die `id` gibt es schon in A2_04, und sie steht in beiden Apps hinten, wie bei `Person`. Jedes neue Formular bekommt eine neue ID, und `toPerson()` übernimmt sie. In A3_01 wird sie wichtiger: Beim Update sagt sie, **welche** Person das Formular bearbeitet. Die neue ID nach dem Speichern setzt im Screen außerdem Fokus und Fehleranzeige zurück.

**Merksatz:** `PersonForm` hält die Eingabe so, wie sie getippt wurde. Sie darf unfertig oder fehlerhaft sein und hat deshalb Defaults (`""`). `Person` muss gültig sein und hat für die Namen keine Defaults.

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
)
```

| Neues Feld | Warum? |
|---|---|
| `isNew` | Derselbe Editor dient für Create und Update. Beim Speichern entscheidet `isNew`, ob `_repository.create()` oder `_repository.update()` aufgerufen wird. |
| `mode` | Der Editor kann jetzt laden, speichern oder einen Fehler zeigen. `mode` sagt, in welchem Zustand er gerade ist. Scheitert das Laden, trägt der Modus auch den Fehler. Siehe Abschnitt 4. |

---

## 4. EditorMode: neu in A3_01

```kotlin
sealed interface EditorMode {
   data object Loading : EditorMode                                  // Person wird aus Room geladen
   data class LoadFailed(val failure: PersonLoadFailure) : EditorMode // Laden ist gescheitert
   data object Ready : EditorMode                                    // Formular kann bearbeitet werden
   data object Saving : EditorMode                                   // Person wird gespeichert

   // Welche Intents in diesem Zustand gelten.
   fun allows(intent: PersonIntent): Boolean = when (intent) {
      PersonIntent.Cancel -> this == Ready || this is LoadFailed
      PersonIntent.RetryLoad -> this is LoadFailed
      else -> this == Ready
   }
}
```

**Warum gibt es das?** In A2_04 gab es nichts zu laden, und das Speichern lief unbemerkt im Hintergrund. In A3_01 muss der Screen zeigen, was gerade passiert.

**Warum ein `sealed interface` und nicht mehrere Booleans?** Man könnte auch `isLoading`, `isSaving` und `hasLoadError` verwenden. Dann wäre aber auch `isLoading = true` **und** `isSaving = true` möglich. Das ergibt keinen Sinn. `mode` hat immer **genau einen** Wert. Unmögliche Kombinationen gibt es dadurch nicht.

**Warum keine einfache Enum?** Der Zustand `LoadFailed` braucht eine Meldung. Als `data class` trägt er sie selbst: `LoadFailed(failure)`. Einen Zustand `LoadFailed` ohne Meldung kann man gar nicht bauen. Mit einer Enum bräuchte der UiState ein zweites Feld daneben, und nur ein Kommentar würde beide verbinden.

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

Das ViewModel prüft jeden Intent zuerst mit `mode.allows(intent)`. Die Regel steht also beim Zustand selbst und lässt sich ohne ViewModel testen (`EditorModeTest`). Ein doppelter Klick auf „Speichern“ wird deshalb ignoriert, auch wenn der Button noch sichtbar war.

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

Ein `sealed interface` legt fest, dass es genau diese beiden Fälle gibt. Ein `when` über `PersonLoadFailure` muss beide Fälle behandeln. Der Compiler prüft das. Beide Fälle tragen eine `message`, die der Screen direkt anzeigt. Der Fehler steckt im Zustand `EditorMode.LoadFailed(failure)`.

---

## 6. PersonFormMapping: Formular ↔ Domain

Die Datei `PersonFormMapping.kt` übersetzt zwischen Formular und Domain. A2_04 hat sie schon, dort kennt sie nur die beiden Namen. In A3_01 kommen E-Mail, Telefon und Bild dazu, und damit die Übersetzung zwischen `""` und `null`.

```
            toPersonForm()              normalized()           toPerson()
Person ──────────────────▶ PersonForm ──────────────▶ PersonForm ──────────▶ Person
(aus Room)                 (Eingabe)                  (aufbereitet)          (geprüft)
   null  ──▶ ""                                                        "" ──▶ null
```

```kotlin
// Ein Textfeld braucht einen String. Aus null wird deshalb ein leerer Text.
fun Person.toPersonForm(): PersonForm = PersonForm(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.orEmpty(),
   phone = phone.orEmpty(),
   imagePath = imagePath,
)

// Erst Save entfernt Leerzeichen an den Rändern.
// Während der Eingabe würde das bei Doppelnamen stören.
fun PersonForm.normalized(): PersonForm = copy(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
      email = sanitizeEmailInput(email.trim()),
      phone = sanitizePhoneInput(phone.trim()),
   )

// Save ruft dieses Mapping erst nach der Validierung auf.
fun PersonForm.toPerson(): Person = Person(
   id = id,
   firstName = firstName,
   lastName = lastName,
   email = email.toNullableInput(),
   phone = phone.toNullableInput(),
   imagePath = imagePath,
)

// Ein leeres optionales Feld wird in der Domain zu null.
fun String.toNullableInput(): String? =
   trim().takeUnless(String::isEmpty)
```

**Warum erst beim Save trimmen?** Würde man bei jedem Tastendruck trimmen, könnte man „Anna Lena“ nicht eintippen. Das Leerzeichen nach „Anna“ wäre sofort weg. In A2_04 ist das schon so gelöst. In A3_01 werden zusätzlich E-Mail und Telefon bereinigt.

**Ablauf beim Speichern in A3_01:**

1. `normalized()` bereitet das Formular auf.
2. Der `PersonValidator` prüft es. Bei einem Fehler bricht Save ab.
3. Erst danach macht `toPerson()` daraus eine Person.
4. `create()` oder `update()` speichert sie, je nach `isNew`.

In A2_04 gibt es Schritt 1, 3 und 4, aber keine Prüfung und kein Update.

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
   val isLoading: Boolean = false,
   val people: List<Person> = emptyList(),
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

**Wer zeigt das Laden?** In beiden Apps ruft der Adapter den Screen immer auf, und der Screen entscheidet anhand des UiState. A2_04 kennt zwei Fälle: Laden (Fortschrittsanzeige) und Daten (Liste, auch leer). A3_01 fügt einen dritten Fall dazu: Fehler (Meldung und Retry). Aus `if`/`else` wird `if`/`else if`/`else`.

Die Liste kommt hier mit einem `String?` aus. Es gibt nur **eine** Art von Fehler, und der Screen braucht nur den Text. Beim Editor gibt es zwei Fälle, deshalb dort das eigene `PersonLoadFailure`.

---

## 9. PeopleIntent: was der Nutzer in der Liste tun kann

**A2_04**

```kotlin
sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Update(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
}
```

**A3_01**

```kotlin
sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Update(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
```

| Änderung | Warum? |
|---|---|
| `RetryLoad` neu | Der Button „Erneut versuchen“ nach einem Ladefehler. |

Sonst bleibt alles gleich. Schon in A2_04 tragen `Update` und `Remove` nur die ID und nicht die ganze Person. Das ViewModel sucht die aktuelle Person selbst in seiner Liste. So arbeitet es nie mit einer veralteten Kopie, die die Liste vor dem Klick hatte. Das Repository löscht ebenfalls per ID: `remove(id)`.

Auch die Callbacks heißen in beiden Apps gleich: `onUpdate` und `onRemove`. Vom Klick bis zum Repository steht überall „Remove“. Nur das DAO sagt `delete`, weil das der Begriff von SQL und Room ist.

`Create` (FAB „Neu“) und `Update` gibt es schon in A2_04. Beide haben auch in A3_01 noch keine Wirkung, weil es noch keine Navigation gibt. Sie kommt in A3_03.

---

## 10. PersonScreen: von Einzelwerten zu `state` und `onIntent`

Hier ändert A3_01 bewusst etwas Bestehendes.

**A2_04**

```kotlin
fun PersonScreen(
   firstName: String,                     // State ↓
   onFirstNameChange: (String) -> Unit,   // Event ↑
   lastName: String,                      // State ↓
   onLastNameChange: (String) -> Unit,    // Event ↑
   onSave: () -> Unit,                    // Event ↑
   onCancel: () -> Unit,                  // Event ↑
   modifier: Modifier,
)
```

**A3_01**

```kotlin
fun PersonScreen(
   state: PersonUiState,
   onIntent: (PersonIntent) -> Unit,
   modifier: Modifier = Modifier,
   validator: PersonValidator = koinInject(),
)
```

**Warum in A2_04 Einzelwerte?** So sieht man State Hoisting am deutlichsten: Jeder Wert kommt von oben, jedes Ereignis geht als eigener Callback nach oben. Der Screen kennt weder `PersonUiState` noch `PersonIntent`. In A2_03 nutzen ihn deshalb drei verschiedene Stateholder.

**Warum in A3_01 `state` und `onIntent`?** Der Editor hat jetzt vier Felder, ein Bild, Retry und einen Modus. Mit Einzelwerten bräuchte der Screen über zehn Parameter. Mit `state` und `onIntent` bleiben es zwei. Der Adapter gibt nur noch `viewModel::onIntent` weiter. Der Screen meldet jede Aktion als Intent, so wie es das ViewModel erwartet.

Das Prinzip bleibt gleich: State nach unten, Ereignisse nach oben. Nur die Form der Schnittstelle ändert sich.

Der `PeopleScreen` behält einzelne Callbacks (`onUpdate`, `onRemove`, `onRetry`). Er hat wenige Aktionen, und jede braucht nur eine ID.

---

## Zusammenfassung

| Typ | A2_04 → A3_01 | Grund in einem Satz |
|---|---|---|
| `Person` | + `email`, `phone`, `imagePath` (Default `null`) | Mehr Daten pro Person, optional als `null` |
| `PersonForm` | + `email`, `phone`, `imagePath`, `@Immutable` | Mehr Eingabefelder; die `id` dient jetzt auch dem Update |
| `PersonUiState` | + `isNew`, `mode` | Editor kann laden, speichern und Fehler zeigen |
| `EditorMode` | neu (`sealed interface`) | Genau ein Zustand statt mehrerer Booleans; `LoadFailed` trägt den Fehler |
| `PersonLoadFailure` | neu | Zwei Fehlerfälle beim Laden: nicht gefunden oder Lesefehler |
| `PersonFormMapping` | erweitert | Übersetzt zusätzlich zwischen Formular (`""`) und Domain (`null`) |
| `PersonIntent` | + `EmailChange`, `PhoneChange`, `RetryLoad` | Neue Felder und Retry |
| `PeopleUiState` | + `loadFailure` | Ladefehler im Screen sichtbar |
| `PeopleIntent` | + `RetryLoad` | Retry nach einem Ladefehler |
| `PersonScreen` | Einzelwerte → `state` + `onIntent` | Mehr Felder und Aktionen, zwei Parameter statt über zehn |

## Wie geht es in Kapitel 3 weiter?

Die Typen des Editors bleiben von A3_01 bis A3_05 gleich. Es ändern sich einzelne Regeln im Editor, vor allem wächst die Liste:

| App | Änderung |
|---|---|
| A3_02 | Meldungen wie „Person gespeichert“ werden zu Effects (`PersonEffect`, `PeopleEffect`). Die UiStates bleiben gleich. |
| A3_03 | Navigation: Save und Cancel schließen den Editor. `allows()` erlaubt Cancel in jedem Modus außer `Saving` und Retry nur bei `Failed`. Bei `NotFound` führt der Button zurück zur Liste. |
| A3_04 | `Remove` wird zu `RequestRemove` und `ConfirmRemove`: Löschen mit Rückfrage. |
| A3_05 | `Remove` blendet nur aus. Neu sind `UndoRemove`, `CommitRemove`, `RestoreHandled` und zwei Felder im `PeopleUiState`: Löschen mit Rückgängig. Die Rückfrage aus A3_04 entfällt. |

## Fragen zur Selbstkontrolle

1. Warum ist `email` in `PersonForm` ein `String`, in `Person` aber ein `String?`?
2. Welche sinnlose Kombination verhindert `EditorMode`, die mit `isLoading` und `isSaving` möglich wäre?
3. Warum trägt `PeopleIntent.Remove` nur die ID und nicht die ganze Person?
4. Was passiert bei `Cancel`, wenn eine vorhandene Person bearbeitet wird?
5. Warum ruft Save `toPerson()` erst **nach** der Validierung auf?
