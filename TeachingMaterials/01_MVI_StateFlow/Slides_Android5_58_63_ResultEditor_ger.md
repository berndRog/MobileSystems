# Folientexte – 5.1.2 Room: Result, EditorMode und Use Cases

> **Arbeitsstand:** Entwurf für Android-5, Folien 58–63. Die PowerPoint-Datei ist noch nicht geändert. Die Kotlin-Ausschnitte stammen aus A5_01_PeopleRoom3. Auslassungen sind mit `...` markiert.

Der Entwurf ersetzt den bisherigen Weg „`onSuccess`/`onFailure` wird zu `getOrThrow`“. Der aktuelle Code verarbeitet ein Result direkt.

Format je Folie: Titel · Label · Text · Code/Grafik · Kernaussage · ggf. Sprechernotiz.

| Folie | Bisher in Android-5 | Neu |
|---|---|---|
| 58 | `onSuccess`/`onFailure` wird zu `getOrThrow` | Result direkt verarbeiten |
| 59 | `confirmRemove()` mit `try`-`catch` | `onSuccess` und `onFailure` in `confirmRemove()` |
| 60 | Anpassungen PersonViewModel | Result-Vertrag und Cancellation |
| 61 | `loadPerson()` mit `getOrThrow()` | Die fünf Zustände im `EditorMode` |
| 62 | `save()` mit `getOrThrow()` | `load()` |
| 63 | `save()` mit `getOrThrow()` | `save()` |
| neu | – | Wann lohnt sich ein Use Case? |

---

## Folie 58 – Result direkt verarbeiten

**Titel:** 5.1.2 Room – Result direkt verarbeiten  Label: A5_01_PeopleRoom3

**Text:**

| | Umweg über eine Exception | Direkt |
|---|---|---|
| Repository | Exception → `Result.failure` | Exception → `Result.failure` |
| ViewModel | `getOrThrow()` → Exception → `catch` | `onFailure` |
| `try`/`catch` im ViewModel | nötig | entfällt |

- Das Repository hat den Fehler schon in ein Result umgewandelt.
- `getOrThrow()` macht daraus wieder eine Exception. Das ViewModel muss sie erneut fangen.
- Ein gemeinsamer `catch` fängt auch Fehler aus der Meldung oder aus dem ViewModel.
- Dann erscheint „Speichern fehlgeschlagen“, obwohl Room schon gespeichert hat.
- `onFailure` behandelt nur den Fehler des Repository.

> **Kernaussage:** Ein Fehler wird einmal umgewandelt. Danach bleibt er ein Result.

**Sprechernotiz:** `getOrThrow()` bleibt sinnvoll, wenn ein Fehler die ganze Operation beenden soll. `Seed` nutzt das beim Anlegen der Beispielbilder.

---

## Folie 59 – onSuccess und onFailure

**Titel:** 5.1.2 Room – onSuccess und onFailure  Label: A5_01_PeopleRoom3, PeopleViewModel

```kotlin
private fun confirmRemove(id: String) {
   val item = findPerson(id) ?: return
   viewModelScope.launch {
      delay(_timing.delayWrite)
      _repository.remove(id)
         .onSuccess { _effects.showMessage(R.string.message_person_removed, item.fullName) }
         .onFailure { _effects.showError(R.string.error_person_remove, it) }
   }
}
```

**Text:**
- `remove()` liefert ein `Result<Unit>`.
- `onSuccess` läuft nur nach einem Erfolg, `onFailure` nur nach einem Fehler.
- `it` enthält in `onFailure` die Ursache. Der EffectDispatcher schreibt sie ins Log.
- Das ViewModel ändert die Liste nicht. Room sendet nach dem Löschen eine neue Liste.

> **Kernaussage:** Erfolg und Fehler stehen als zwei Zweige direkt am Aufruf.

**Sprechernotiz:** Beide Funktionen geben das Result zurück. Deshalb lassen sie sich verketten. Sie sind `inline`. Deshalb darf ein Zweig suspendierende Funktionen wie `showMessage` aufrufen.

---

## Folie 60 – Result-Vertrag und Cancellation

**Titel:** 5.1.2 Room – Result-Vertrag und Cancellation  Label: A5_01_PeopleRoom3

```kotlin
// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IPersonRepository {
   // Success mit null bedeutet: Room kennt diese ID nicht.
   suspend fun findById(id: String): Result<Person?>
   ...
}
```

```kotlin
override suspend fun update(person: Person): Result<Unit> =
   resultOf(block = {
      checkUpdated(_personDao.update(person.toPersonDto()))
   })
```

| Was passiert? | Was liefert das Repository? | Was macht das ViewModel? |
|---|---|---|
| Person gefunden | `Result.success(person)` | Formular zeigen |
| ID unbekannt | `Result.success(null)` | NotFound zeigen |
| Zugriff gescheitert | `Result.failure(…)` | Fehler zeigen, Retry anbieten |
| Coroutine abgebrochen | wirft `CancellationException` | nichts, die Coroutine endet |

**Text:**
- Wer ein Result erzeugt, hält den Vertrag ein. Hier ist das das Repository.
- `resultOf` aus Shared übernimmt diese Aufgabe.
- `checkUpdated` macht aus einem Write ohne Wirkung einen Fehler.
- Cancellation ist kein Fehler. Sie gehört deshalb nie in ein Result.
- Das ViewModel verlässt sich auf den Vertrag und prüft nicht noch einmal.

> **Kernaussage:** Das Repository hält den Vertrag ein. Das ViewModel bleibt dadurch einfach.

---

## Folie 61 – EditorMode: fünf Zustände

**Titel:** 5.1.2 Room – EditorMode: fünf Zustände  Label: A5_01_PeopleRoom3

```kotlin
sealed interface EditorMode {
   data object Loading : EditorMode
   data class LoadFailed(val failure: PersonLoadFailure) : EditorMode
   data object Ready : EditorMode
   data object Saving : EditorMode
   data object ImportingImage : EditorMode

   fun allows(intent: PersonIntent): Boolean = when (intent) {
      PersonIntent.Cancel -> this != Saving
      PersonIntent.RetryLoad -> this is LoadFailed && failure is PersonLoadFailure.Failed
      is PersonIntent.FirstNameChange, ... -> this == Ready || this == ImportingImage
      else -> this == Ready
   }
}
```

```mermaid
stateDiagram-v2
   [*] --> Loading: Person bearbeiten
   [*] --> Ready: Person anlegen
   Loading --> Ready: Person gefunden
   Loading --> LoadFailed: null oder Fehler
   LoadFailed --> Loading: Retry, nur bei Failed
   Ready --> ImportingImage: Galeriebild gewählt
   ImportingImage --> Ready: kopiert oder Fehler
   Ready --> Saving: Save mit gültigem Formular
   Saving --> Ready: Fehler
   Saving --> [*]: Saved
   Loading --> [*]: Cancelled
   LoadFailed --> [*]: Cancelled
   Ready --> [*]: Cancelled
   ImportingImage --> [*]: Cancelled
```

| Aktion | Loading | LoadFailed | Ready | ImportingImage | Saving |
|---|:---:|:---:|:---:|:---:|:---:|
| Text ändern | – | – | ✓ | ✓ | – |
| Bild wählen, aufnehmen, entfernen | – | – | ✓ | – | – |
| Save | – | – | ✓ | – | – |
| Retry | – | nur Failed | – | – | – |
| Cancel, System Back | ✓ | ✓ | ✓ | ✓ | – |

**Text:**
- Drei Flags wie `isLoading`, `isSaving` und `isEditingImages` erlauben acht Kombinationen. Die meisten davon ergeben keinen Sinn.
- Der Modus hat immer genau einen Wert.
- `LoadFailed` ist eine `data class` und trägt den Fehler. Eine Enum könnte das nicht.
- `allows()` steht beim Zustand. Das ViewModel prüft damit jeden Intent an einer Stelle. `EditorModeTest` prüft die Regeln ohne ViewModel.
- Nach `Saved` oder `Cancelled` sperrt `_isFinished` alle weiteren Intents.

> **Kernaussage:** Der Editor ist immer in genau einem Zustand. Der Zustand bestimmt die erlaubten Aktionen.

**Sprechernotiz:** `_isFinished` ist kein sechster Zustand. Der Screen zeigt bis zum Ende der Exit-Animation den letzten Modus.

---

## Folie 62 – PersonViewModel: load()

**Titel:** 5.1.2 Room – PersonViewModel: load()  Label: A5_01_PeopleRoom3

```kotlin
private fun load(id: String) {
   // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
   _stateFlow.update { it.copy(mode = EditorMode.Loading) }
   viewModelScope.launch {
      delay(_timing.delayRead)
      _repository.findById(id).onSuccess { person ->
         if (person == null) {
            failLoad(PersonLoadFailure.NotFound(
               _strings.getString(R.string.error_person_not_found),
            ))
         } else {
            _stateFlow.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
         }
      }.onFailure {
         Alog.e("<-PersonViewModel", "Failed to load person", it)
         failLoad(PersonLoadFailure.Failed(_strings.getString(R.string.error_person_load)))
      }
   }
}
```

**Text:**
- Drei Ergebnisse: Person, `null`, Fehler
- Formular und Modus wechseln in einem Update. Der Screen sieht keinen Zwischenstand.
- `failLoad()` setzt `LoadFailed(failure)`. Der Modus trägt den Fehler.
- Der Fehler bleibt als State sichtbar. Er ist kein Effect.
- Nur `Failed` erlaubt Retry. Bei `NotFound` hilft kein neuer Versuch.

> **Kernaussage:** Jedes Ergebnis des Repository führt zu genau einem neuen Zustand.

---

## Folie 63 – PersonViewModel: save()

**Titel:** 5.1.2 Room – PersonViewModel: save()  Label: A5_01_PeopleRoom3

```kotlin
private fun save(current: PersonUiState) {
   val form = current.form.normalized()
   updateForm { form }
   validator.validatePerson(form)?.let { error ->
      _effects.launchShowError(error)
      return
   }
   // Der Write verwendet genau diesen geprüften Snapshot.
   val person = form.toPerson()
   // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
   setMode(EditorMode.Saving)
   viewModelScope.launch {
      delay(_timing.delayWrite)
      val result = if (current.isNew) _repository.create(person)
         else _repository.update(person)
      result.onSuccess {
         _isFinished = true
         // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
         _effects.emit(PersonEffect.Saved(person.fullName))
      }.onFailure {
         setMode(EditorMode.Ready)
         _effects.showError(R.string.error_person_save, it)
      }
   }
}
```

**Text:**
1. Formular aufbereiten und im UiState zeigen
2. Prüfen – bei einem Fehler bleibt der Editor `Ready`
3. Person als Snapshot bilden
4. Modus `Saving` setzen, danach die Coroutine starten
5. Erfolg: `Saved` senden – Fehler: zurück zu `Ready`, das Formular bleibt erhalten

- Save zweimal gedrückt → der zweite Intent trifft auf `Saving` und bleibt ohne Wirkung
- AppNavigation übersetzt `Saved` in `PopReason.SAVE` und zeigt danach die Meldung.

> **Kernaussage:** Erst prüfen, dann sperren, dann schreiben. Nur ein Erfolg schließt den Editor.

**Sprechernotiz:** Der Bildpfad gehört zum Formular. `save()` schreibt ihn wie jeden anderen Wert. Die Bilddatei selbst fasst `save()` nicht an.

---

## Zusatzfolie – Wann lohnt sich ein Use Case?

**Titel:** 5.1.2 Room – Wann lohnt sich ein Use Case?  Label: A5_01_PeopleRoom3 / A5_10_PeopleRetrofit

| | Lokal mit Room (A5_01) | REST mit Bild-Upload (A5_10) |
|---|---|---|
| Bild | Datei liegt schon im privaten Verzeichnis | Datei muss zum Server |
| Schritte beim Speichern | 1. Zeile schreiben | 1. Bild hochladen, URL erhalten 2. Person mit dieser URL speichern |
| Was kann scheitern? | der Write | der Upload oder der Write |
| Regel zwischen den Schritten | keine | Ohne erfolgreichen Upload kein Write |
| Wer koordiniert? | niemand, ein Aufruf genügt | `PersonUcSave` |

```mermaid
flowchart LR
   subgraph ROOM["A5_01: ein Schritt"]
      V1[PersonViewModel] --> R1[PersonRepository] --> D1[(Room)]
   end
   subgraph REST["A5_10: zwei Schritte, eine Regel"]
      V2[PersonViewModel] --> U[PersonUcSave]
      U -->|1. Bild hochladen| I[POST /images]
      I -->|imageUrl| U
      U -->|2. Person speichern| P[POST oder PUT /people]
   end
```

**Text:**
- Ein Use Case bündelt fachliche Schritte, die zusammengehören.
- Bei lokalem CRUD würde er nur den Aufruf des Repository weitergeben.
- Beim Upload enthält er eine echte Regel: erst hochladen, dann auf das Bild verweisen.
- Das ViewModel kennt diese Regel nicht. Es wartet auf ein einziges Result.

> **Kernaussage:** Ein Use Case lohnt sich, wenn es etwas zu koordinieren gibt. Eine Schicht ohne eigene Aufgabe macht den Code nur länger.

**Sprechernotiz:** A4_01 und A5_01 speichern ohne Use Case, denn ein Write genügt. A5_02 prüft vor dem Speichern einer Probefahrt, ob das Auto frei ist. Dafür gibt es [TDriveUcSave](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/TDriveUcSave.kt). A5_10 zeigt den REST-Ablauf in [PersonUcSave](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt).

---

## Notwendige weitere Überarbeitung

Die folgenden Folien zeigen noch einen früheren Stand. Dieser Entwurf ersetzt sie nicht.

**Vom Auftrag benannt**

| Präsentation | Folien | Grund |
|---|---|---|
| Android-4 | 13–29 | Use Cases am Beispiel `PersonUcCreate` und `PersonUcUpdate`. Die Begründung muss zur Zusatzfolie passen. |
| Android-5 | 22 | `PersonUiState` mit einzelnen Flags und `person` statt `EditorMode` |

**Beim Abgleich zusätzlich gefunden, alle in Android-5**

| Folien | Grund |
|---|---|
| 11, 19 | Nennen Use Cases im Ablauf von A5_01 |
| 28, 29, 37, 39, 41 | `remove(person)` und `delete(dto)` statt `remove(id)` und `deleteById(id)` |
| 32–34 | Koin mit Use Cases und Bildsession |
| 40 | `resultOf` fängt auf der Folie `Exception`, in Shared `Throwable`. |
| 43–47, 51–55 | `observePeople()` mit `ensureActive`, `cancelAndJoin` oder `try`-`catch`. Der aktuelle Code nutzt `_observation?.cancel()` und `onSuccess`/`onFailure`. |
| 57 | `confirmRemove()` mit Use Case. Passt nicht mehr zur neuen Folie 59. |

Quellen: [EditorMode](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_update/EditorMode.kt) · [PersonViewModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_update/PersonViewModel.kt) · [PeopleViewModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) · [IPersonRepository](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt) · [PersonRepository](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt)
