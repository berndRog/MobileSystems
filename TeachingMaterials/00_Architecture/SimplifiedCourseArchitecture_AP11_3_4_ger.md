# AP 11.5a – Konsolidierter Entwurf der vereinfachten Kursarchitektur

**Pilotarchitektur aus AP 11.6. Testkonsolidierung in AP 11.7a.**

## 1. Zielsetzung und Referenzstand

AP 11.5a konsolidiert den Entwurf für `A5_01_PeopleRoom3` im fünften Bachelorsemester.
Option C ist die Grundlage. Dateien bleiben im privaten Speicher und
Room speichert ihre Pfade. Das Formular hält den aktuellen Pfad.
Single Navigation, klare Schichten und der reaktive Room-Flow bleiben
Lerngegenstände. Picker, Effect-Versand, `resultOf` und der
Navigator sind bereitgestellte Infrastruktur.

Der Auftrag nennt `develop/simplified` als Arbeitsbranch. V1-Referenz
ist `33828162` (`editor-v1-accepted-2026-12-15`). Die frühere V1-Analyse und der
Abnahmebericht liefern den Vergleich zum Editor mit Bildsession.
Die festgehaltenen V1-Prüfsummen werden im bisherigen Messumfang mit
den vorhandenen Quellen abgeglichen. Der Git-Stand ist hier eine
Auftragsangabe. Der Kotlin-Entwurf wurde weder kompiliert noch ausgeführt.

Grundlagen sind [Entscheidungspapier](../../../LanguagePilot_Claude/Entscheidungspapier_Kursarchitektur_5Semester.md),
[AGENTS.md](../../AGENTS.md), [Result-Analyse](../01_MVI_StateFlow/PersonEditorResultAnalysis10_2j3_ger.md),
[V1-Bericht](../01_MVI_StateFlow/PersonEditorStateImplementation10_2j2_ger.md),
[Single Navigation](../03_Navigation3/Slides_SharedSingleNavigation_ger.md)
und [Codebeispiele](../03_Navigation3/SharedNavigationCodeExamples.md).

## 2. Architekturübersicht

```mermaid
flowchart LR
   subgraph App ["A5_01 · Anwendungscode"]
      Nav["AppNavigation"]
      Adapter["PersonAdapter · Scaffold"]
      Screen["PersonScreen"]
      VM["PersonViewModel"]
      State["PersonUiState"]
      Intent["PersonIntent"]
      Effect["PersonEffect"]
      List["PeopleViewModel"]
      Read["PersonReadModel"]
      Port["IPersonRepository"]
      Repo["PersonRepository"]
      DAO["IPersonDao · Room"]
      Start["MainActivity / MainApplication"]
   end
   subgraph Infra ["Shared · bereitgestellte Infrastruktur"]
      Gallery["GalleryPickerHandlerSingle"]
      Camera["CameraPickerHandler"]
      Files["ImageFileStorage"]
      Transport["EffectDelegate / Dispatcher"]
      Single["Single Navigation"]
   end
   Nav --> Single
   Nav --> Adapter
   Adapter --> Screen
   Screen --> Intent --> VM
   VM --> State --> Adapter
   VM --> Effect --> Transport --> Adapter
   Adapter --> Nav
   Adapter --> Gallery --> Adapter
   Adapter --> Camera --> Adapter
   Camera --> Files
   VM --> Files
   VM --> Port --> Repo --> DAO
   List --> Port
   List --> Read --> DAO
   Start --> Nav
   Files --> Private["Privates Bildverzeichnis"]
```

**Eigenständige ReadModels bleiben verbindlicher Teil der Kursarchitektur.**
In A5_01 bleiben `IPersonReadModel`, `PersonReadModel` und die
Listenprojektion unverändert. `PeopleViewModel` bezieht seine Liste
weiterhin als reaktiven Room-Flow aus dem ReadModel. Auch die ReadModels
für UsedCars und REST bleiben bestehen. Retrofit verwendet One-Shot
Reads und Paging behält seine eigenständige Variante.

Das Repository übernimmt den Einzelabruf und die Writes. Der Editor
verwendet es direkt. Das ReadModel beobachtet die Room-Abfrage und
liefert die Listenprojektion unabhängig vom Einzelzugriff.

## 3. Bildpersistenz ohne Session

### Galerie und Kamera

Der Adapter sendet die URI der Galerieauswahl als Intent. Das
ViewModel ruft direkt `IImageFileStorage.copyImageToAppStorage` auf.
Dieses API erzeugt eine neue Datei mit UUID und `createNewFile()`,
kopiert und meldet den lokalen Pfad. Erst ein erfolgreicher Import
setzt den Formularpfad. Bei einem Fehler bleibt der alte Pfad
erhalten. `ImportingImage` sperrt Save und weitere Bildaktionen.
Endet der Visit vorher durch Cancel, besteht die Datei gegebenenfalls
ohne Referenz weiter. Ein spätes Import-Ergebnis darf den auslaufenden
UiState noch aktualisieren. Der Abschluss-Guard verhindert ein Save
mit diesem Pfad.

Der vorhandene `CameraPickerHandler` bereitet eine private JPEG-Datei
und deren FileProvider-URI vor. Er hält den ausstehenden Pfad über
`rememberSaveable`. Abbruch und ein ungültiges Result werden technisch
im Handler bereinigt, soweit seine Operation abgeschlossen werden
kann. Bei Erfolg prüft der Storage den bestätigten Pfad und der
Handler reicht ihn weiter. Das ViewModel übernimmt ihn nur in Ready
und während eines offenen Visits. Es kopiert ihn nicht erneut.
Bei einem späten Ergebnis bleibt eine bestätigte Datei liegen.
Die Handler bleiben auch gegenüber Loading und Fehlerdarstellung
an derselben Stelle der Composition. Ein Ergebnis vor Ready wird
im Kursentwurf verworfen.

Quellen sind [GalleryPickerHandlerSingle](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/GalleryPickerHandlerSingle.kt),
[CameraPickerHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/images/CameraPickerHandler.kt)
und [ImageFileStorage](../../Shared/src/main/java/de/rogallab/mobile/shared/data/local/io/ImageFileStorage.kt).

### Fachliche Datei- und Datenbankfolgen

| Ablauf | Nach der Formularaktion oder dem Write | Datei-Lebensdauer |
| --- | --- | --- |
| Create mit Bild | Der Import liefert B. Erst Create schreibt die neue Person mit B. | Die Datei B existiert vor dem Write. Danach referenziert Room sie. |
| Update mit unverändertem Bild | Der bestehende Pfad A wird wieder gespeichert. | A bleibt am selben Ort. |
| Update mit neuem Bild | Vor Save bleibt A in Room. Das Formular zeigt B. Update speichert B. | A und B bleiben als Dateien erhalten. A kann ohne Referenz bleiben. |
| Update ohne bisheriges Bild | Bei bisher `null` speichert der Snapshot den gewählten Pfad B oder weiterhin `null`. | Die Auswahl wird gegebenenfalls zuvor geschrieben. Es gibt kein altes Bild zu behandeln. |
| Bild entfernen | Remove setzt nur den Formularpfad auf `null`. Save übernimmt `null`. | A bleibt als Datei erhalten. |
| Cancel nach Import | Der Visit endet. Room behält A oder `null`. | B bleibt als nicht referenzierte Datei liegen. Ein verspätet fertiggestellter Import hat dieselbe Folge. |
| Person löschen | Nach Bestätigung löscht das Repository genau eine Zeile anhand ihrer ID. Room liefert die geänderte Liste. | Die Datei und etwaige weitere Verweise auf sie bleiben erhalten. |

Die drei Use Cases für Personen-CRUD verlieren ihre Session-Aufgabe
und entfallen im Pilot. Die Liste verwendet eine ID aus der aktuellen
Projektion. Deshalb genügt `DELETE WHERE id`; beim Löschen wird weder
die vollständige Person noch ein Bild geladen. Ein Delete ohne
betroffene Zeile bleibt ein Result-Fehler. Create und Update behalten
die bisherigen Row-Checks. Ein Log nach einem wirksamen Write ist
kein Teil des Repository-Entwurfs.

## 4. App-Start und Dateilebensdauer

`MainApplication` und `MainActivity` bleiben gegenüber V1 unverändert.
Koin lädt die App-, Effect-, Utilities- und Storage-Module. Room
öffnet asynchron und ruft bei einer neuen Datenbank den vorhandenen
Seed-Callback auf. Die Activity bindet die Navigation direkt ein.
`Seed` speichert die Drawables mit den festen Personen-IDs als
Dateinamen. Galerie und Kamera erzeugen weiterhin eindeutige
Dateinamen für importierte Bilder.

Die Kursarchitektur akzeptiert unreferenzierte lokale Bilddateien.
Cancel, Replace, Remove und das Löschen einer Person lassen die
fertigen lokalen Dateien bestehen. Shared behandelt weiterhin
unvollständige Kameraaufnahmen und fehlgeschlagene Dateiimporte.
Diese Entscheidung gilt für den lokalen Speicher. Der REST-Vertrag
mit Upload vor dem Datensatz-Write steht in Abschnitt 11.

[MainApplication](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/MainApplication.kt) ·
[MainActivity](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/MainActivity.kt) ·
[SeedDatabase](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/local/SeedDatabase.kt)

## 5. EditorMode und Zustandsübergänge

Die fünf Modi passen in eine Enum. Ein LoadFailed benötigt zusätzlich
die vorhandene Fehlerart samt Text für Darstellung und Retry.
Die Mode/Fehler-Kombination wird in einem Update gesetzt. Der
`PersonUiState` enthält keine zusätzlichen Busy-Flags. `isNew` bleibt
für Titel und Wahl des Writes. PersonForm bewahrt seine Aufgabe.
Er hält Rohtext und den optionalen Pfad. Save baut daraus nach
Validierung die Domain-Entity.

| Ausgang | Ereignis | Übergang und Beobachtung |
| --- | --- | --- |
| Start, vorhandene Person | Abruf | Loading, dann Ready mit Formular, LoadFailed(NotFound) bei null oder LoadFailed(Failed) bei erwartetem Fehler. |
| Start, neue Person | Formular öffnen | Ready mit leerem Formular. |
| LoadFailed(Failed) | Retry | Loading mit derselben ID. NotFound bietet Cancel/Back. |
| Ready | Text, Kamera oder Remove | Formular aktualisieren. Kamera übernimmt einen bestätigten lokalen Pfad, Remove setzt null. |
| Ready | Galerie | ImportingImage vor dem Start des Kopierens. Success übernimmt den Pfad. Failure meldet einen Fehler, solange der Visit offen ist. Die regulären Result-Pfade geben Ready frei. |
| ImportingImage | Text, Cancel, System Back | Text darf weitergehen. Cancel und Back senden den Abschluss ohne Dateioperation. Andere Bildaktionen und Save bleiben gesperrt. |
| Ready | Save | Zeige den normalisierten Wert. Bei ungültigem Formular bleibt Ready. Bei gültigem Snapshot vor dem Write Saving. |
| Saving | weiterer Intent oder System Back | Weitere Änderungen und Cancel sind gesperrt. Der Back-Handler konsumiert Back bei aktivem Entry. |
| Saving | Write-Result | Erwartetes Failure gibt Ready frei und meldet den Fehler. Success nimmt den Abschluss genau einmal an. |
| Loading, LoadFailed, Ready | Cancel oder System Back | Abschluss als Cancel, ohne suspendierenden Discard. |
| Abschluss angenommen | weiterer Intent, Callback oder spätes Load/Import-Result | Der Guard sperrt weitere Intents. Ein laufender Load oder Import darf den auslaufenden UiState noch ändern. Es folgt kein Write oder neuer Import-Fehler-Effect. |

`private var isFinished = false` bleibt ein monotoner Guard im
ViewModel. Intents und reguläre Coroutine-Fortsetzungen werden auf
dem Main Thread verarbeitet. Cancel setzt den Guard synchron.
Ein erfolgreicher Write setzt ihn vor `Saved`. Der Adapter liest
den Guard nicht. Die Navigation hält den Entry während der
Exit-Animation kurz am Leben. Der Guard sperrt dort weitere
Intents, auch wenn ein spätes Result den UiState noch ändert.

Abbruch eines Jobs während oder nach einem Write ist kein Beweis,
dass Room nichts geschrieben hat. Nach einem unklaren Ausgang liefert
ein neuer Abruf den autoritativen Datenstand. Die Navigation und der
Erfolgstext folgen erst auf ein gültiges Success. Ein Ausfall der
nachgelagerten Meldung führt zu keinem zweiten Write und wird nicht
als Persistierungsfehler übersetzt.

## 6. Vollständige Kotlin-Dateien

Die Verzeichnisse und Pakete der Pilot-App bleiben erhalten.
Die folgenden 14 Dateien enthalten den vollständigen Entwurf.
AP 11.7k hat die Codeblöcke mit den überarbeiteten Kommentaren
abgeglichen. Die Kotlin-Tokens entsprechen `fcd95d1c` mit Ausnahme der Änderungen am PersonViewModel aus AP 11.7m.
`PersonForm`, `PersonLoadFailure`, `PersonInputMapping`,
`PersonValidator`, `PersonDto`, `AppDatabase`, `SeedDatabase`,
`PersonReadModel`, `IPersonReadModel`, Listenmodelle,
`PeopleAdapter`, `effectModule`, `Globals`, `AppTiming`,
`NavigationKeys`, `MainApplication` und `MainActivity`
referenzieren weiterhin ihre vorhandene Implementierung.
Die drei entfallenden Use Cases stehen in Abschnitt 9.

### `EditorMode.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/EditorMode.kt` · Status **geändert**.
Ausschließlich lokales Editor-Paket.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

enum class EditorMode {
   Loading,
   LoadFailed,
   Ready,
   ImportingImage,
   Saving,
}

/*
 * Didaktik
 * Ein Editor durchläuft wenige, klar getrennte Zustände. Früher beschrieben
 * mehrere Flags wie isLoading und isSaving diesen Ablauf. Flags erlauben aber
 * auch sinnlose Kombinationen. Der Editor könnte dann gleichzeitig laden und
 * speichern.
 *
 * Eine Enum hat immer genau einen Wert. Unzulässige Kombinationen gibt es
 * dadurch nicht mehr. Der Modus bestimmt die Darstellung im Screen und die
 * erlaubten Intents im ViewModel.
 *
 * Einen Modus für das Schließen gibt es nicht. Der Screen zeigt bis zum Ende
 * der Animation den letzten Modus. Weitere Intents sperrt das ViewModel mit
 * isFinished.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum eine Enum besser passt als mehrere Flags.
 */
~~~

### `PersonUiState.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonUiState.kt` · Status **geändert**.
Compose Immutable, PersonForm, PersonLoadFailure und EditorMode.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   // Nur LoadFailed setzt diesen Wert.
   val loadFailure: PersonLoadFailure? = null,
)
~~~

### `PersonIntent.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonIntent.kt` · Status **geändert**.
Android Uri und fachliche Nutzlasten.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri

sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data class EmailChange(val email: String) : PersonIntent
   data class PhoneChange(val phone: String) : PersonIntent
   data class GalleryImageSelected(val sourceUri: Uri) : PersonIntent
   data class CameraImageTaken(val imagePath: String) : PersonIntent
   data class ImageFailed(val message: String) : PersonIntent
   data object RemoveImage : PersonIntent
   data object RetryLoad : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}
~~~

### `PersonEffect.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonEffect.kt` · Status **geändert**.
Fachliche Abschluss- und Fehlerereignisse für den Adapter.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEffect {
   data class ShowError(val message: String) : PersonEffect
   // Saved und Cancelled beenden den Visit. AppNavigation wählt dazu den
   // passenden PopReason.
   data class Saved(val fullName: String) : PersonEffect
   data object Cancelled : PersonEffect
}
~~~

### `PersonViewModel.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt` · Status **geändert**.
Repository, Bildspeicher, Validator, Formular-Mapping, AppTiming und Shared Effects.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class PersonViewModel(
   personId: String?,
   private val repository: IPersonRepository,
   private val storage: IImageFileStorage,
   private val strings: IStringProvider,
   private val validator: PersonValidator,
   effectDelegate: EffectDelegate<PersonEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   private val id = personId?.toNullableInput()

   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _tag = "<-PersonViewModel",
   )

   // Ohne id legt der Editor eine neue Person an (Create).
   // Mit id ändert er eine vorhandene Person (Update).
   private val state = MutableStateFlow(
      PersonUiState(
         form = if (id == null) PersonForm() else PersonForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var isFinished = false

   init {
      // Nur beim Update lädt der Editor zuerst die Person aus Room.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> importImage(intent.sourceUri)
         // Der Picker hat die Datei schon gespeichert und geprüft.
         is PersonIntent.CameraImageTaken ->
            updateForm { it.copy(imagePath = intent.imagePath) }
         is PersonIntent.ImageFailed -> effectsOut.launchShowError(intent.message)
         PersonIntent.RemoveImage -> updateForm { it.copy(imagePath = null) }
         PersonIntent.RetryLoad -> load(checkNotNull(id))
         PersonIntent.Save -> save(current)
         PersonIntent.Cancel -> {
            isFinished = true
            effectsOut.launchEmit(PersonEffect.Cancelled)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: PersonIntent,
      current: PersonUiState,
   ): Boolean = when (intent) {
      PersonIntent.Cancel -> current.mode != EditorMode.Saving
      PersonIntent.RetryLoad -> current.mode == EditorMode.LoadFailed &&
         current.loadFailure is PersonLoadFailure.Failed
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> current.mode == EditorMode.Ready ||
         current.mode == EditorMode.ImportingImage
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Person in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         delay(timing.delayRead)
         repository.findById(id).onSuccess { person ->
            if (person == null) {
               failLoad(PersonLoadFailure.NotFound(
                  strings.getString(R.string.error_person_not_found),
               ))
            } else {
               state.update { it.copy(form = person.toPersonForm(), mode = EditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", "Failed to load person", it)
            failLoad(PersonLoadFailure.Failed(strings.getString(R.string.error_person_load)))
         }
      }
   }

   // Die Galerie liefert nur eine Content-URI auf ein fremdes Bild.
   // Der Storage kopiert es deshalb in das private Verzeichnis der App.
   // Das Formular erhält den Pfad dieser Kopie.
   private fun importImage(uri: Uri) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.ImportingImage)
      viewModelScope.launch {
         storage.copyImageToAppStorage(uri)
            .onSuccess { path -> updateForm { it.copy(imagePath = path) } }
            .onFailure {
               // Nach Cancel soll kein Fehler mehr auf der Liste erscheinen.
               if (!isFinished) effectsOut.showError(SharedR.string.error_image_save, it)
            }
         setMode(EditorMode.Ready)
      }
   }

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validatePerson(form)?.let { error ->
         effectsOut.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val person = form.toPerson()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         delay(timing.delayWrite)
         val result = if (current.isNew) repository.create(person)
            else repository.update(person)
         result.onSuccess {
            isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            effectsOut.emit(PersonEffect.Saved(person.fullName))
         }.onFailure {
            setMode(EditorMode.Ready)
            effectsOut.showError(R.string.error_person_save, it)
         }
      }
   }

   private fun updateForm(change: (PersonForm) -> PersonForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: PersonLoadFailure) {
      // Modus und Fehler wechseln zusammen. Der Screen sieht keinen
      // Zwischenstand.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
   }
}

/*
 * Didaktik
 * Das ViewModel ist die Mitte des MVI-Musters. Der Adapter sendet einen
 * Intent. allows prüft an einer Stelle, ob der EditorMode ihn erlaubt. Danach
 * ändert das ViewModel den UiState, und Compose zeichnet den Screen neu.
 *
 * Der UiState beschreibt, was dauerhaft sichtbar ist. Dazu gehören Formular,
 * Modus und Ladefehler.
 *
 * Fehlermeldungen und Anweisungen zur Navigation gelten nur einmal. Das
 * ViewModel sendet sie als Effects an den Adapter zurück. ShowError zeigt
 * eine Fehlermeldung. Saved und Cancelled führen zurück zur Liste. Nach Saved
 * erscheint dort die Erfolgsmeldung.
 *
 * Repository und Storage liefern ein Result. onSuccess und onFailure
 * behandeln beide Fälle direkt am Aufruf. Cancellation ist kein Fehler. Sie
 * beendet die Coroutine und erreicht keinen der beiden Zweige.
 *
 * Save läuft in einer festen Reihenfolge: aufbereiten, prüfen, sperren,
 * schreiben. Nur ein Erfolg schließt den Editor. Nach einem Fehler bleibt das
 * Formular erhalten.
 *
 * Das Formular hält nur den Bildpfad. Erst Save schreibt ihn in Room. Cancel
 * ändert weder Room noch vorhandene Dateien. Nicht mehr verwendete
 * Bilddateien bleiben liegen. Das nimmt dieses Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können Intents, UiState, Effects und Result in einem ViewModel
 *   verbinden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 * - Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.
 */
~~~

### `IPersonRepository.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/repositories/IPersonRepository.kt` · Status **geändert**.
Domain-Entity Person und Kotlin Result.

~~~kotlin
package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Person

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IPersonRepository {
   // Success mit null bedeutet: Room kennt diese ID nicht.
   suspend fun findById(id: String): Result<Person?>
   suspend fun create(person: Person): Result<Unit>
   suspend fun update(person: Person): Result<Unit>
   suspend fun remove(id: String): Result<Unit>
}
~~~

### `PersonRepository.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt` · Status **geändert**.
IPersonDao, DTO-Mapping, resultOf und Row-Checks.

~~~kotlin
package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.domain.utilities.resultOf

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
// Die check-Funktionen erkennen einen Write ohne Wirkung.
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {
   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(block = {
         checkInserted(_personDao.insert(person.toPersonDto()))
      })

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = {
         checkUpdated(_personDao.update(person.toPersonDto()))
      })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         checkDeleted(_personDao.deleteById(id))
      })
}

/*
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und Room. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. ViewModels kennen dadurch weder
 * SQL noch Tabellen.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt
 * die Umwandlung. Der Vertrag steht im Interface. Deshalb brauchen die
 * ViewModels kein try und kein catch.
 *
 * Room meldet auch dann keinen Fehler, wenn ein Update keine Zeile trifft.
 * Die check-Funktionen prüfen deshalb die Zahl der Zeilen. Ohne sie würde die
 * App einen Erfolg melden, obwohl nichts gespeichert ist.
 *
 * Ein lokaler Write braucht nur einen Aufruf des DAO. Das ViewModel verwendet
 * das Repository deshalb ohne Use Case. Ein Use Case lohnt sich erst, wenn
 * mehrere Schritte zusammengehören.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu Room in ein Result umwandeln.
 * - Sie können die Aufgabe eines Repository beschreiben.
 * - Sie können begründen, wann ein Use Case entfallen darf.
 */
~~~

### `IPersonDao.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/IPersonDao.kt` · Status **geändert**.
Room 3, PersonDto und Coroutine Flow. Das vorhandene Schema bleibt gültig.

~~~kotlin
package de.rogallab.mobile.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IPersonDao {
   // Room sendet nach jedem Write eine neue Liste.
   @Query("SELECT * FROM Person ORDER BY lastName, firstName")
   fun observeAll(): Flow<List<PersonDto>>

   @Query("SELECT * FROM Person WHERE id = :personId LIMIT 1")
   suspend fun findById(personId: String): PersonDto?

   // ABORT schützt eine vorhandene Person mit derselben ID.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDtos: List<PersonDto>)

   @Update
   suspend fun update(personDto: PersonDto): Int

   @Query("DELETE FROM Person WHERE id = :personId")
   suspend fun deleteById(personId: String): Int

   @Query("SELECT COUNT(*) FROM Person")
   suspend fun count(): Int
}

/*
 * Didaktik
 * Das DAO beschreibt den Zugriff auf die Tabelle. Room erzeugt die
 * Implementierung und prüft das SQL schon beim Kompilieren.
 *
 * Es gibt zwei Arten von Zugriffen. observeAll liefert einen Flow und damit
 * immer wieder neue Listen. Eine suspendierende Funktion liefert genau ein
 * Ergebnis. Für eine sichtbare Liste passt der Flow, für das Laden einer
 * Person der Einzelzugriff.
 *
 * update und deleteById geben die Zahl der betroffenen Zeilen zurück. Das
 * Repository erkennt daran, ob ein Write gewirkt hat.
 *
 * Lernziele
 * - Sie können für eine Abfrage zwischen Flow und suspend wählen.
 * - Sie können das Ergebnis eines Write auswerten.
 */
~~~

### `PeopleViewModel.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt` · Status **geändert**.
Reaktives ReadModel, Repository, AppTiming und Shared Effects.

~~~kotlin
package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val readModel: IPersonReadModel,
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val state = MutableStateFlow(PeopleUiState())
   val stateFlow = state.asStateFlow()
   private var observation: Job? = null

   init {
      observePeople()
   }

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null) observePeople()
         PeopleIntent.Create -> effectsOut.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> effectsOut.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = strings.getString(R.string.error_people_observe)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      effectsOut.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findPerson(id) ?: return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { effectsOut.showError(R.string.error_person_remove, it) }
      }
   }
   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): PersonListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * ReadModel. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Deshalb entfernt confirmRemove die Person nicht selbst aus dem UiState. Es
 * löscht nur die Zeile in Room. Room bleibt damit die einzige maßgebliche
 * Datenquelle.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der
 * Snackbar.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar.
 * Retry startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können begründen, warum die Liste nach einem Write nicht neu geladen
 *   wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
~~~

### `PersonAdapter.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt` · Status **geändert**.
PersonViewModel, Lifecycle, Shared Picker, EffectHandler, Material-3-Scaffold und PersonScreen.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigationevent.NavigationEventInfo
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.images.CameraPickerHandler
import de.rogallab.mobile.shared.ui.images.GalleryPickerHandlerSingle
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.R as SharedR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onSaved: (String) -> Unit,
   onCancelled: () -> Unit,
   onError: (String) -> Unit,
   imageFileStorage: IImageFileStorage = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
   val pickerError = stringResource(SharedR.string.error_image_save)

   // Der Handler bleibt beim Speichern aktiv. Sonst würde Back den Visit vor
   // dem Ende des Write schließen.
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && lifecycle.isAtLeast(Lifecycle.State.RESUMED),
      onBackCompleted = { viewModel.onIntent(PersonIntent.Cancel) },
   )
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is PersonEffect.Saved -> onSaved(effect.fullName)
         PersonEffect.Cancelled -> onCancelled()
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

   // Die Picker liegen außerhalb des PersonScreen. So bleiben ihre Launcher
   // bei jedem Moduswechsel registriert.
   // Ein Ergebnis während Loading verwirft das ViewModel.
   GalleryPickerHandlerSingle(
      onImageSelected = { viewModel.onIntent(PersonIntent.GalleryImageSelected(it)) },
   ) { gallery ->
      CameraPickerHandler(
         imageFileStorage = imageFileStorage,
         onPhotoStored = { viewModel.onIntent(PersonIntent.CameraImageTaken(it)) },
         onError = { viewModel.onIntent(PersonIntent.ImageFailed(pickerError)) },
      ) { camera ->
         val actionsEnabled = isActiveDestination && state.mode == EditorMode.Ready &&
            !camera.isBusy
         val failure = state.loadFailure

         Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
               TopAppBar(
                  title = {
                     val title = if (state.isNew) R.string.person_create else R.string.person_detail
                     Text(stringResource(title))
                  },
                  navigationIcon = {
                     IconButton(
                        enabled = actionsEnabled || isActiveDestination && failure != null,
                        onClick = {
                           val intent = if (failure == null) PersonIntent.Save else PersonIntent.Cancel
                           viewModel.onIntent(intent)
                        },
                     ) {
                        val action = if (failure == null) R.string.action_save else R.string.action_back
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
                     }
                  },
               )
            },
            snackbarHost = {
               if (isActiveDestination) {
                  val personId = state.form.id.takeUnless { state.isNew }
                  SnackbarHost(
                     hostState = snackbarHostState,
                     modifier = Modifier.testTag("personSnackbarHost:$personId"),
                  )
               }
            },
         ) { padding ->
            // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
            // zweites Mal einrechnet.
            PersonScreen(
               state = state,
               isActiveDestination = isActiveDestination,
               cameraBusy = camera.isBusy,
               actionsEnabled = actionsEnabled,
               onIntent = viewModel::onIntent,
               onSelectPhoto = gallery.selectFromGallery,
               onTakePhoto = camera.takePhoto,
               modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            )
         }
      }
   }
}

/*
 * Didaktik
 * Der Adapter steht zwischen ViewModel und Screen. Er sammelt den UiState und
 * gibt ihn an den PersonScreen weiter. Eingaben gehen als Intents zurück an
 * das ViewModel. So bleibt der Datenfluss in beide Richtungen sichtbar.
 *
 * Der Adapter bündelt außerdem die Technik, die Android vorgibt. Galerie und
 * Kamera sind eigene Activities. Ihre Ergebnisse kommen später über einen
 * Callback an. Der Adapter macht daraus Intents. Das ViewModel braucht
 * deshalb keine Kenntnis von Activities.
 *
 * Einmalige Ereignisse meldet das ViewModel als Effects, zum Beispiel Saved
 * oder Cancelled. Der Adapter navigiert nicht selbst. Er ruft nur die
 * Callbacks von AppNavigation auf.
 *
 * Jeder Screen besitzt sein eigenes Scaffold. Deshalb liegen TopAppBar und
 * SnackbarHost hier und nicht in AppNavigation. Während einer Animation sind
 * zwei Entries sichtbar. Nur der aktive Entry zeigt dann Meldungen.
 *
 * Lernziele
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 * - Sie können Ergebnisse von Galerie und Kamera als Intents weitergeben.
 * - Sie können begründen, warum der Adapter nicht selbst navigiert.
 */
~~~

### `PersonScreen.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt` · Status **geändert**.
PersonUiState, PersonIntent, Material-3-Inhalt, Shared InputValueString und ImageSelection.

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.InputValueString
import de.rogallab.mobile.shared.ui.images.ImageSelection
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonForm
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_detail.PersonUiState
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import org.koin.compose.koinInject

@Composable
fun PersonScreen(
   state: PersonUiState,
   isActiveDestination: Boolean,
   cameraBusy: Boolean,
   actionsEnabled: Boolean,
   onIntent: (PersonIntent) -> Unit,
   onSelectPhoto: () -> Unit,
   onTakePhoto: () -> Unit,
   modifier: Modifier = Modifier,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonScreen", "Composition #${nComp.intValue++}") }

   val failure = state.loadFailure
   Box(modifier = modifier) {
      when (state.mode) {
         EditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         EditorMode.LoadFailed -> {
            checkNotNull(failure)
            Column(
               modifier = Modifier.align(Alignment.Center).padding(24.dp),
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(
                  text = failure.message,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(bottom = 16.dp),
               )
               val retry = failure is PersonLoadFailure.Failed
               Button(
                  enabled = isActiveDestination,
                  onClick = { onIntent(if (retry) PersonIntent.RetryLoad else PersonIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         else -> {
            PersonFields(
               form = state.form,
               actionsEnabled = actionsEnabled,
               canCancel = isActiveDestination && state.mode != EditorMode.Saving,
               importing = state.mode == EditorMode.ImportingImage || cameraBusy,
               onIntent = onIntent,
               onSelectPhoto = onSelectPhoto,
               onTakePhoto = onTakePhoto,
               modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                  .verticalScroll(rememberScrollState()),
            )
            if (state.mode == EditorMode.Saving) {
               Box(
                  // Das leere clickable fängt Berührungen während des
                  // Speicherns ab.
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                     ),
                  contentAlignment = Alignment.TopCenter,
               ) {
                  CircularProgressIndicator(modifier = Modifier.size(64.dp))
               }
            }
         }
      }
   }
}

@Composable
private fun PersonFields(
   form: PersonForm,
   actionsEnabled: Boolean,
   canCancel: Boolean,
   importing: Boolean,
   onIntent: (PersonIntent) -> Unit,
   onSelectPhoto: () -> Unit,
   onTakePhoto: () -> Unit,
   modifier: Modifier,
   validator: PersonValidator = koinInject(),
) {
   Column(modifier = modifier) {
      if (importing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      InputValueString(
         value = form.firstName,
         onValueChange = { onIntent(PersonIntent.FirstNameChange(it)) },
         label = stringResource(R.string.firstname),
         leadingIcon = Icons.Default.AccountCircle,
         validate = validator::validateFirstName,
         keyboardType = KeyboardType.Text,
         imeAction = ImeAction.Next,
      )
      InputValueString(
         value = form.lastName,
         onValueChange = { onIntent(PersonIntent.LastNameChange(it)) },
         label = stringResource(R.string.lastname),
         leadingIcon = Icons.Default.Person,
         validate = validator::validateLastName,
         keyboardType = KeyboardType.Text,
         imeAction = ImeAction.Next,
      )
      InputValueString(
         value = form.email.orEmpty(),
         onValueChange = { onIntent(PersonIntent.EmailChange(it)) },
         label = stringResource(R.string.email),
         leadingIcon = Icons.Default.Email,
         validate = validator::validateEmail,
         keyboardType = KeyboardType.Email,
         imeAction = ImeAction.Next,
      )
      InputValueString(
         value = form.phone.orEmpty(),
         onValueChange = { onIntent(PersonIntent.PhoneChange(it)) },
         label = stringResource(R.string.phone),
         leadingIcon = Icons.Default.Phone,
         validate = validator::validatePhone,
         keyboardType = KeyboardType.Phone,
         imeAction = ImeAction.Done,
      )
      ImageSelection(
         fullName = "${form.firstName} ${form.lastName}".trim(),
         imagePath = form.imagePath,
         imageActionsEnabled = actionsEnabled,
         height = 200.dp,
         onSelectPhoto = onSelectPhoto,
         onTakePhoto = onTakePhoto,
         onRemovePhoto = { onIntent(PersonIntent.RemoveImage) },
      )
      Row(
         modifier = Modifier.fillMaxWidth(),
         horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
      ) {
         OutlinedButton(
            onClick = { onIntent(PersonIntent.Cancel) },
            enabled = canCancel,
         ) {
            Text(stringResource(R.string.action_cancel))
         }
         Button(
            onClick = { onIntent(PersonIntent.Save) },
            enabled = actionsEnabled && form.firstName.isNotEmpty() && form.lastName.isNotEmpty(),
         ) {
            Text(stringResource(R.string.action_save))
         }
      }
   }
}

/*
 * Didaktik
 * Der Screen ist reine Darstellung. Er erhält den UiState und zeichnet ihn.
 * Eingaben meldet er als Intents. Eigene Formularwerte hält er nicht. Dieses
 * Muster heißt State Hoisting.
 *
 * Der EditorMode entscheidet, was sichtbar ist: Fortschritt, Fehlertext oder
 * Formular. Weil immer genau ein Modus gilt, genügt ein when.
 *
 * Deaktivierte Buttons helfen dem Nutzer. Sie ersetzen aber keine Prüfung.
 * Über einen Intent entscheidet immer das ViewModel.
 *
 * Lernziele
 * - Sie können die Darstellung aus einem Modus ableiten.
 * - Sie können einen Screen ohne eigenen fachlichen Zustand aufbauen.
 */
~~~

### `AppNavigation.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt` · Status **geändert**.
Konkrete App-Keys, Shared Single Navigation, gemeinsamer Snackbar-Controller und Koin.

~~~kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val strings = koinInject<IStringProvider>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das ViewModel der Liste liegt oberhalb der Entries. So bleibt es während
   // eines Editor-Visits erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Liste und Editor teilen diesen Zustand. Eine Meldung übersteht so den
   // Wechsel zwischen beiden.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            // Erst die Aktion der Snackbar sendet ConfirmRemove.
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     peopleViewModel.onIntent(
                        PeopleIntent.ConfirmRemove(personId),
                     )
                  },
               )
            },
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // Das ViewModel liegt im ViewModelStore dieses Entry. Jeder Visit
         // erhält deshalb ein eigenes ViewModel.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onSaved = { fullName ->
               // Ist dieser Visit nicht mehr aktiv, liefert navigateBack
               // false.
               // Dann erscheint auch keine Meldung.
               if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
                  snackbarController.showMessage(
                     strings.getString(R.string.message_person_saved, fullName),
                  )
               }
            },
            onCancelled = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            onError = { message ->
               if (navigationState.isActive(key)) snackbarController.showError(message)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

/*
 * Didaktik
 * AppNavigation verbindet die Features mit der Navigation. Hier treffen
 * NavKeys, ViewModels, Adapter und Snackbar zusammen. Kein Feature kennt ein
 * anderes Feature.
 *
 * Der Editor meldet Saved oder Cancelled. Das sind fachliche Ergebnisse.
 * Shared kennt nur den PopReason, und dieser wählt die Animation.
 * AppNavigation übersetzt zwischen beiden Welten. Deshalb bleibt Shared
 * unabhängig von der App.
 *
 * Jeder Callback nennt mit key seinen Absender. Der Navigator führt ihn nur
 * aus, wenn dieser Visit noch aktiv ist. Ein doppelter Klick oder ein später
 * Effect bleibt so ohne Folgen.
 *
 * Die Lebensdauer folgt der Position im Code. Das ViewModel der Liste liegt
 * oberhalb der Entries und bleibt erhalten. Das ViewModel des Editors gehört
 * zu seinem Entry und endet mit ihm.
 *
 * Lernziele
 * - Sie können fachliche Effects mit der technischen Navigation verbinden.
 * - Sie können einen Callback an seinen Visit binden.
 * - Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
 */
~~~

### `Seed.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/local/Seed.kt` · Status **geändert**.
Drawable-Ressourcen, IImageFileStorage, PersonDto und feste Dateinamen.

~~~kotlin
package de.rogallab.mobile.data.local

import de.rogallab.mobile.R
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageFileFormat
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput
import java.util.Locale
import kotlin.random.Random

class Seed(
   private val _imageFileStorage: IImageFileStorage,
) {

   // Feste IDs und Random(0) erzeugen immer dieselben Beispieldaten.
   suspend fun createPersonDtos(): List<PersonDto> {

      val personDtos = mutableListOf<PersonDto>()

      val firstNames = listOf(
         "Arne", "Berta", "Cord", "Dagmar", "Ernst", "Frieda", "Günter", "Hanna",
         "Ingo", "Johanna", "Klaus", "Luise", "Martin", "Nadja", "Otto", "Patrizia",
         "Quirin", "Rebecca", "Stefan", "Tanja", "Uwe", "Veronika", "Walter", "Xenia",
         "Yannick", "Zwantje")
      val lastNames = listOf(
         "Arndt", "Bauer", "Conrad", "Diehl", "Engel", "Fischer", "Graf", "Hoffmann",
         "Imhoff", "Jung", "Klein", "Lang", "Meier", "Neumann", "Olbrich", "Peters",
         "Quart", "Richter", "Schmidt", "Thormann", "Ulrich", "Vogel", "Wagner", "Xander",
         "Yakov", "Zander")
      val emailProvider = listOf("gmail.com", "icloud.com", "outlook.com",
         "t-online.de", "gmx.de", "freenet.de", "mailbox.org", "posteo.de", "yahoo.com", "web.de")
      val random = Random(0)

      val drawables = listOf(
         R.drawable.man_01, R.drawable.woman_01, R.drawable.man_02, R.drawable.woman_02,
         R.drawable.man_03, R.drawable.woman_03, R.drawable.man_04, R.drawable.woman_04,
         R.drawable.man_05, R.drawable.woman_05, R.drawable.man_06, R.drawable.woman_06,
         R.drawable.man_07, R.drawable.woman_07, R.drawable.man_08, R.drawable.woman_08,
         R.drawable.man_09, R.drawable.woman_09, R.drawable.man_10, R.drawable.woman_10,
         R.drawable.man_11, R.drawable.woman_11, R.drawable.man_12, R.drawable.woman_12,
         R.drawable.man_13, R.drawable.woman_13
      )

      drawables.forEachIndexed { index, drawableId ->

         val firstName = firstNames[index]
         val lastName = lastNames[index]

         val provider = emailProvider[index % emailProvider.size]
         val email = sanitizeEmailInput(
            "${firstName.lowercase(locale = Locale.ROOT)}." +
               "${lastName.lowercase(locale = Locale.ROOT)}@$provider")

         val phone = sanitizePhoneInput(
            "0${random.nextInt(1234, 9999)} " +
               "${random.nextInt(100, 999)}-" +
               "${random.nextInt(10, 9999)}")

         val uuidString = String.format(
            Locale.ROOT, "%02d000000-0000-0000-0000-000000000000", index + 1)

         // Room speichert nur den Pfad. getOrThrow beendet den Seed bei einem
         // Fehler.
         // So entsteht keine Person mit einem ungültigen Bildpfad.
         val imagePath = _imageFileStorage.saveDrawableToAppStorage(
            drawableResId = drawableId,
            fileName = uuidString,
            format = ImageFileFormat.Jpeg,
            quality = 90,
         ).getOrThrow()

         val person = PersonDto(
            id = uuidString,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,
            imagePath = imagePath
         )
         personDtos.add(person)
      }

      return personDtos
   }

}

/*
 * Didaktik
 * Feste Personen-IDs und Dateinamen machen die Beispielbilder reproduzierbar.
 *
 * Lernziele
 * - Sie können einer Beispielperson dauerhaft eine Bilddatei zuordnen.
 */
~~~

### `appModules.kt`

Pfad `A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/di/appModules.kt` · Status **geändert**.
Room-Bindings, Feature-ViewModels und IImageFileStorage aus dem Shared-Modul.

~~~kotlin
package de.rogallab.mobile.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext

fun appModule(dispatcherIo: CoroutineContext = Dispatchers.IO): Module = module {
   single { AppTiming() }
   single<CoroutineContext>(named("dispatcherIo")) { dispatcherIo }
   single<CoroutineDispatcher>(named("dispatcherIo")) {
      // Room erwartet einen CoroutineContext. Das ReadModel braucht daraus
      // nur den Dispatcher.
      requireNotNull(get<CoroutineContext>(named("dispatcherIo"))[ContinuationInterceptor]
         as? CoroutineDispatcher)
   }
   single { Seed(_imageFileStorage = get()) }
   single { SeedDatabase(_seed = get()) }
   single<AppDatabase> {
      Room.databaseBuilder<AppDatabase>(context = androidContext(), name = Globals.databaseName)
         .setDriver(BundledSQLiteDriver())
         .setQueryCoroutineContext(get<CoroutineContext>(named("dispatcherIo")))
         .addCallback(get<SeedDatabase>())
         .build()
   }
   single<IPersonDao> { get<AppDatabase>().personDao() }
   single<IPersonRepository> { PersonRepository(_personDao = get()) }
   single<IPersonReadModel> {
      PersonReadModel(
         _personDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         repository = get(),
         storage = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         timing = get(),
      )
   }
   viewModel {
      PeopleViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         timing = get(),
      )
   }
}
~~~

## 7. Result und Cancellation

Die erwartbaren Fehler von Room und Storage kommen als
`Result.failure` zurück. Die Result-Erzeuger werfen
`CancellationException` weiter. Das ViewModel verarbeitet Success
und Failure direkt mit `onSuccess` und `onFailure`.
`getOrThrow()` bleibt im Seed eine Kompositionsgrenze. Ein
fehlgeschlagener Dateizugriff bricht dort die Erzeugung eines
Datensatzes mit ungültiger Bildreferenz ab.

PersonViewModel setzt `ImportingImage` und `Saving` synchron. Beide
Operationen verwenden danach gewöhnliches `viewModelScope.launch`.
Ein einzelner Operationsjob wird nicht unabhängig vom ViewModel
abgebrochen. Bei Freigabe des ViewModels entfällt die Rückkehr
zu Ready. Die geprüften Room- und Storage-Aufrufe führen keine
editorbezogenen Timeouts oder separat abbrechbaren Jobs ein. Die regulären Result-Pfade setzen den Modus direkt.
Die Room-Cancellation-Semantik und der Main-Thread-Vertrag gelten
dafür weiter. Cancel ist während Saving gesperrt. Der frühe
Abschluss-Guard sperrt einen Write nach Cancel, selbst wenn
der Navigations-Effect noch im Channel liegt.

| Stelle | Prüfung bzw. Ablaufgrenze | Begründung und späterer Nachweis |
| --- | --- | --- |
| PersonViewModel · Einstieg in Import und Save | Modus synchron setzen, dann `launch` | Der zweite Intent sieht den neuen Modus sofort. Ein Write-Gate prüft doppelte Saves, ein Copy-Gate Save während Import. |
| PersonViewModel · Load und Galerie nach Suspension | Keine explizite Coroutine-Kontextprüfung | Ein auslaufender Editor kann einen späten Zustand anzeigen. Der Guard sperrt alle weiteren Intents. Der Import meldet nach angenommenem Cancel keinen neuen Fehler. Ein Gate prüft den fachlichen Vertrag bei später Rückgabe. |
| PersonViewModel · Save nach Suspension | `Saved` folgt nur auf Success. Der EffectDispatcher prüft den Kontext | Ein Fehler im Effect-Pfad wird nicht als Persistierungsfehler eingeordnet. Ein abgebrochener Write kann bereits sichtbar sein. Ein nachgelagerter Abruf klärt den Stand. |
| PeopleViewModel · Room-Flow | Vorige Collection bei Retry abbrechen. `collect` verarbeitet den bestehenden Flow | Der Flow liefert bei gewöhnlichem Lesefehler ein Failure und endet. Eine neue Collection liefert wieder Daten. Ein Room-/Flow-Test prüft beide Pfade. |
| AppNavigation · Abschluss und Fehler | `navigateBack(from = key, …)` bzw. `isActive(key)` | Die Meldung nach Save folgt einem akzeptierten Pop. Ein später Effect darf keinen neuen Visit schließen. Integrationstests prüfen die Zielbindung. |
| Shared · EffectDispatcher | Vor Versand und Fehleraufbereitung vorhandene Kontextprüfungen | Abbruch beendet die Effect-Verarbeitung auch nach einem bereits wirksamen Write. Shared und seine Verträge bleiben unverändert. |

Der Editor benötigt damit weder `try/finally`, `UNDISPATCHED`
noch eigene `ensureActive()`-Aufrufe. Die Room-Schreibgrenze und
der Versand eines Effects bleiben getrennt. Das Verhalten der
Dateioperationen bei eigenen technischen Fehlern bleibt Aufgabe
des vorhandenen Shared-Storage und der Picker.

[EffectDispatcher](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDispatcher.kt) ·
[PersonReadModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt)

## 8. Navigation und Koin

Im `AppNavigation` bleiben der Root oberhalb des EntryProviders
und die App-Keys gleich. Die bestehenden SingleNav-Komponenten
bleiben auch für System Back und Predictive Back zuständig.
Der aktive PersonAdapter konsumiert System Back, solange sein
Lifecycle RESUMED ist. Saving blockiert Cancel im ViewModel. Während
ImportingImage schließt Cancel sofort. Eingehende Picker-Callbacks
enden am Abschluss-Guard. Bei `Saved` entsteht die Erfolgsmeldung
im Host erst nach einem erfolgreichen, einmaligen `navigateBack`.
Der konkrete Entry-Key schützt den nächsten Visit während einer
Exit-Animation. Die Effektgrenze liegt damit außerhalb des Writes.
Bei Cancel genügt derselbe Backstack-Aufruf mit Cancel-Grund.

Das fachliche `BackReason` entfällt. `AppNavigation` übersetzt
`Saved` in `PopReason.SAVE` und `Cancelled` in `PopReason.CANCEL`.
Der `PersonAdapter` besitzt nach dem Muster des `PeopleAdapter`
das Scaffold mit TopAppBar und SnackbarHost. Der `PersonScreen`
stellt Ladezustand, Fehler oder Formular dar. Der Snackbar-TestTag
verwendet die ID im Formular. Bestehende Personen tragen ihre
ID bereits während Loading. Bei einer neuen Person kennzeichnet
`personSnackbarHost:null` den einzigen aktiven Editor-Host. Beide Picker bleiben
außerhalb dieser Darstellungszweige stabil komponiert.

`appModules.kt` bindet das Room-DAO, getrennte Repository- und
ReadModel-Verträge und die Feature-ViewModels. `MainApplication`
bindet das unveränderte `imageStorageModule` ein. Koin liefert
denselben Storage-Singleton für den Editor, die Kamera und Seed.
Die Factory für `IImageEdit` bleibt im vorhandenen Shared-Modul
registriert, der Pilot löst sie nicht auf. `effectModule` erzeugt
pro ViewModel den typisierten Delegate über die beiden Qualifier
`personEffectQualifier` und `peopleEffectQualifier`. Der
Entry-Decorator hält das Person-ViewModel pro Visit.

[PeopleAdapter](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) ·
[Effect-Modul](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/di/effectModule.kt) ·
[Shared Storage-Modul](../../Shared/src/main/java/de/rogallab/mobile/shared/di/imageStorageModule.kt)

## 9. Entfallende Komponenten

| Komponente | Bisherige Verantwortung | V2-Entscheidung | Verbleibende Verbraucher |
| --- | --- | --- | --- |
| `IImageEdit`, `ImageEdit` | Originale, veränderte Auswahl, Commit und Discard | Entfallen in A5_01. Nach Migration aller Verbraucher entfernbar. | A5_13. In A4_02 ist nur ein Import sichtbar. |
| `IImageEditDelegate`, `ImageEditDelegate` | Import und technische Ablehnung mit Session-Ownership | Im Pilot direkter Storage. Shared übergangsweise beibehalten. | A5_13. |
| `ImageChange`, `ImageSelectionMode` | Auswahl-Result und Append/Replace | Für People entfällt der Sessionvertrag. Mehrbild-Listen werden später im Car-Formular geführt. | A5_13. A5_02 führt die Liste der Bilder im Formular. |
| `PersonUcCreate`, `PersonUcUpdate`, `PersonUcDelete` | Write plus Session-Commit bzw. Reload und Datei-Löschen | Lokale Klassen und drei Factory-Bindings in A5_01 entfallen. | Gleichnamige Implementierungen anderer Apps bleiben eigenständig. A5_10 hat seit AP 11.9 den Koordinator `PersonUcSave`. |
| Session-Fabrik und Delegate beim Editor-Start | Pro Visit eine eigene temporäre Dateiauswahl | Im Pilot keine Auflösung und keine lokalen Bindings. Übergangs-Factory in Shared bestehen lassen. | Session-Apps gemäß Tabelle. |
| `IImageFileStorage`, `ImageFileStorage`, Gallery-/CameraPicker und Shared Bildanzeige | Datei- und Android-Technik | Bestehende Infrastruktur mit der technischen Fehlerbehandlung übernehmen. | Auch Beispielbilder und Kamera-Beispiele benutzen den Speicher. |
| V1-Closing, Closable, Reject/Discard-Meldungen | Abschluss und Dateirücknahme koordinieren | Entfallen im Pilot. Fünf Modi, ein Abschluss-Guard, eine fachliche Abschlussanforderung. | V1 bleibt als Referenz. Technischer Abbruch unvollständiger Kameraaufnahmen bleibt im Picker. |
| Fachliches `BackReason` | Save und Cancel an die Navigation weitergeben | `Saved` und `Cancelled` reichen als fachliche Effects aus. Der technische PopReason bleibt erhalten. | Andere Apps behalten ihre fachlichen Typen bis zur eigenen Migration. |

## 10. Gemeinsame Infrastruktur und weitere Lehrprojekte

Die folgende Zuordnung stützt sich auf die tatsächlichen Verwendungen
in den produktiven Quellmengen. Für A5_01 sind keine Änderungen
an Shared nötig. Der Pilot verwendet den Storage aus dem vorhandenen
Shared-Modul. Die Session-Factory und ihre Implementierung bleiben
für die Übergangsphase erhalten. Vor einer späteren
Entfernung sind aktive Nutzer sowie verbleibende Imports und
Testreferenzen zu prüfen.

| Projekt | Heutige Infrastruktur | Spätere Auswirkung des Kursentwurfs |
| --- | --- | --- |
| Shared | Result, privater Storage, Picker, Bildanzeige, Session-APIs, Effects, Navigation | Storage, Picker, Effects und Navigation bleiben. Erst nach Umstellung aller aktiven Nutzer können Session-Dateien und die Session-Factory aus dem Storage-Modul entfallen. |
| A3_01_Material | Datenbank, DAO und `InputValueString` aus Shared, feste Beispielbilder | Umgesetzt. Formular, Mapping und Repository stimmen mit A3_02 überein. Effects fehlen noch, Meldungen stehen im Log. |
| A3_02_EffectHandling | Effects und Snackbar aus Shared, feste Beispielbilder | Seit AP 11.14 umgesetzt. Formular, Mapping und Repository stimmen mit A3_03 überein. Ohne Navigation bleibt der Editor nach Save geöffnet. |
| A3_03_Navigation | Single Navigation aus Shared, feste Beispielbilder | Seit AP 11.13 umgesetzt. Der Editor stimmt mit A3_04 überein. Navigation bleibt das Lernziel: Keys, Entries und Backstack. |
| A3_04_SwipeGestures | Single Navigation aus Shared, feste Beispielbilder | Seit AP 11.11 umgesetzt. Der Editor hält Eingaben in `PersonForm` und hat vier Modi, `ImportingImage` fehlt. Swipe und Rückfrage bleiben das Lernziel. |
| A3_05_SwipeDeleteUndo | Single Navigation aus Shared, feste Beispielbilder, `VisualRemovalDelegate` | Seit AP 11.12 umgesetzt. Der Editor stimmt mit A3_04 überein. Undo bleibt das Lernziel: ausblenden, dann löschen. |
| A4_01_ImagePicker | Single Navigation, Storage und Picker ohne Session | Seit AP 11.10 umgesetzt. Der Editor stimmt mit A5_01 überein. Datenbank und DAO kommen weiter aus Shared. |
| A4_02_CameraXPermissions | Privater Storage, MediaStore und CameraX-Lifecycle | Eigenständiges Permissions-/CameraX-Beispiel. Die Session-Schnittstelle erscheint als Import, kein aktiver Editor-Session-Aufruf wurde gefunden. Capture und Export bleiben. |
| A5_01_PeopleRoom3 | Single Navigation, Room, Picker und Session | Pilot. Room speichert die aktuelle Bildreferenz. Storage und Picker ohne Session. |
| A5_02_UsedCarsRoom3 | Multiple Navigation, Einzel- und Mehrfachpicker ohne Session | Umgesetzt. Drei Editoren folgen dem Muster aus A5_01. `TDriveUcSave` ist der einzige Use Case: Er prüft den Abstand zwischen zwei Probefahrten. |
| A5_10_PeopleRetrofit | Single Navigation, Storage und Picker ohne Session | Seit AP 11.9 umgesetzt. `PersonUcSave` lädt erst das Bild hoch und speichert dann die Person. |
| A5_11_NewsApiRetrofit | Multiple Navigation, keine Bilddateien | Umgesetzt. Ladefehler stehen im UiState, eine neue Suche ersetzt die laufende. Use Cases fehlen, weil jede Aktion aus einem Schritt besteht. |
| A5_12_NewsApiPagingRetrofit | Multiple Navigation, Paging und Bild-Cache | Umgesetzt. Bis auf Paging und Bild-Cache stimmt der Code mit A5_11 überein. `PagingData` steht bewusst in der Domain. |
| A5_13_UsedCarsRetrofit | Multiple Navigation, Einzel- und Mehrfachpicker ohne Session | Umgesetzt. Oberfläche wie A5_02, Datenzugriff wie A5_10. `CarUcSave` lädt neue Bilder der Reihe nach hoch und speichert dann das Auto. Listen kommen fertig vom Server. Die 30-Minuten-Regel prüft nur der Server. |

Ab A3_01 hält der Personen-Editor seine Eingaben in `PersonForm`.
Die A3-Projekte sind damit vollständig umgestellt. A2_03 und A2_04
bleiben bei `Person`. Dort gibt es nur Vor- und Nachnamen und
keine Prüfung.

Das ReadModel-Prinzip gilt in allen Ausbaustufen. Room liefert
weiterhin reaktive Flows. Retrofit behält seine One-Shot Reads.
Paging, statische Beispielbilder und die Undo-Übung behalten ihre
jeweils eigene Aufgabe.

## 11. REST-API-Vertrag für AP 11.8 und AP 11.9

Dieser Vertrag ist umgesetzt, in der PeopleApi mit AP 11.8 und in
A5_10 mit AP 11.9. Dort koordiniert
[PersonUcSave](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt)
die Schritte. Für UsedCars steht die Umstellung noch aus.
Maßgeblich ist **erst hochladen, dann verweisen**. Alle unten genannten
Routen gelten relativ zur vorhandenen API-Basis.

| Vorgang | Vertrag |
| --- | --- |
| Bild hochladen | `POST /images` mit `multipart/form-data`, genau ein Feld `file`. Das Feld enthält den Bildinhalt, nicht einen Clientpfad. Server prüft Größe und zulässiges Bildformat, legt unter einem eigenen eindeutigen Namen ab und überschreibt keine bestehende Datei. |
| Erfolg | HTTP `201 Created`, JSON `{"imageUrl":"<absolute URL zur aktuellen Anfrage>"}`. Die Datenbank speichert nur den relativen Pfad. |
| Person speichern | `POST /people` oder `PUT /people/{id}` mit fachlichen Feldern und `imageUrl`. Die API akzeptiert nur ihre eigenen gültigen Bildreferenzen. Ein fehlendes `imageUrl` wirkt wie `null`. Beides bedeutet „kein Bild“. |
| Fehlgeschlagener Upload | Kein Person-Request. Bei Update bleibt der bisherige Serverdatensatz unverändert. |
| Upload erfolgreich, Write explizit fehlgeschlagen | Das neue Bild darf serverseitig unverknüpft bestehen bleiben. Der bisherige Datensatz bleibt erhalten. Ein Transportabbruch bei einem Write hat einen unklaren Ausgang. Ein erneuter Abruf kann den tatsächlich gespeicherten Stand klären. |
| Unverändertes Bild | Beim PUT die vorhandene `imageUrl` als Wert mitsenden. Kein Upload. |
| Bild entfernen | PUT mit `imageUrl: null`. Die Datei bleibt erhalten. Der frühere DELETE-Unterendpunkt für ein Personenbild entfällt. |
| Server-Prüfung | Die API prüft vor dem Speichern Schema, Bildpfad, Dateiname und Existenz der Datei. Sie vergleicht den Host nicht. Ungültige Referenzen führen zu `400`. |

Der Upload veröffentlicht die fertige Datei nach erfolgreichem Schreiben
und liefert dann die URL. Der Person-Write akzeptiert die Referenz erst,
wenn sie auf ein vorhandenes und zulässiges Bild dieser API verweist.
Unverknüpfte Uploads dürfen auf dem Server bestehen bleiben.

Upload und anschließender Person-Write sind in REST zwei technisch
getrennte Schritte mit einem fachlichen Erfolgsvertrag. Ein Use Case
koordiniert diese Folge und hält einen unveränderlichen Snapshot.
Bei UsedCars sammelt er die URLs aller neuen Bilder einzeln. Bereits
bestehende URLs bleiben an ihrer Position; ein erfolgreicher Satz
neuer URLs wird in derselben Reihenfolge eingefügt. Scheitert ein
Teil-Upload, beginnt noch kein Auto-Write und die bis dahin
hochgeladenen Bilder dürfen unverknüpft bestehen bleiben. Retrofit-
ReadModels bleiben One-Shot Reads und verwenden keine künstlichen
REST-Delays.

## 12. Quantitativer Vergleich

Der implementierte Stand aus AP 11.6 umfasst im gleichen Messumfang 1.011 Kotlin-Codezeilen. Die beiden Fehlerlogs aus AP 11.7a ergänzen drei Codezeilen einschließlich Import. Damit umfasst der Pilot 1.014 Codezeilen, 362 weniger als V1 (26,3 %). Der PersonViewModel umfasst 148, der PeopleViewModel 92 Codezeilen. In AP 11.7m entfallen fünf Codezeilen durch den direkten Aufruf von `launchShowError()`. Neu gemessen mit KotlinLexer 2.5.0 umfasst der PersonViewModel 143 und der App-Messumfang 1.009 Kotlin-Codezeilen. Gegenüber V1 sind das im App-Messumfang 367 Zeilen weniger (26,7 %). Die nachfolgenden Tabellen dokumentieren den früheren Entwurf.

KotlinLexer 2.5.0 misst in allen drei Fassungen dieselben Pfade.
Eine physische Zeile zählt, wenn sie einen Kotlin-Token außerhalb
von Whitespace und Kommentaren enthält. Packages, Imports und
Klammern zählen. Die Textblöcke der beiden Entwürfe wurden mit
derselben Methode wie die V1-Quellen vermessen. Der App-Messumfang
enthält 23 Pfade, einschließlich Startdateien, drei wegfallender
Use Cases, ReadModel und Effect-Modul. Entfallene Dateien zählen
mit null Zeilen. Unveränderte Infrastruktur außerhalb dieses
Messumfangs ist in der App-Summe nicht enthalten.

| Komponente | V1 | AP 11.3 / 11.4 | AP 11.5a |
| --- | ---: | ---: | ---: |
| `EditorMode.kt` | 14 | 8 | 8 |
| `PersonUiState.kt` | 24 | 9 | 9 |
| `PersonIntent.kt` | 15 | 15 | 15 |
| `PersonEffect.kt` | 12 | 6 | 6 |
| `PersonViewModel.kt` | 245 | 157 | 141 |
| `IPersonRepository.kt` | 8 | 9 | 8 |
| `PersonRepository.kt` | 44 | 30 | 28 |
| `IPersonDao.kt` | 35 | 27 | 25 |
| `PeopleViewModel.kt` | 131 | 97 | 94 |
| `PersonAdapter.kt` | 213 | 76 | 129 |
| `PersonScreen.kt` | 130 | 239 | 195 |
| Adapter und Screen zusammen (Zwischensumme) | 343 | 315 | 324 |
| `AppNavigation.kt` | 96 | 99 | 100 |
| `MainApplication.kt` | 43 | 39 | 43 |
| `Seed.kt` | 73 | 74 | 68 |
| `appModules.kt` | 155 | 97 | 74 |
| `MainActivity.kt` | 21 | 39 | 21 |
| Lokaler Dateibereinigungscode (historischer Entwurf) | 0 | 64 | 0 |
| `PersonUcCreate.kt` | 18 | 0 | 0 |
| `PersonUcUpdate.kt` | 18 | 0 | 0 |
| `PersonUcDelete.kt` | 35 | 0 | 0 |
| `PersonReadModel.kt` | 25 | 25 | 25 |
| `IPersonReadModel.kt` | 5 | 5 | 5 |
| `effectModule.kt` | 16 | 16 | 16 |
| **App-Messumfang** | 1.376 | 1.131 | 1.010 |

AP 11.5a spart gegenüber V1 **−366 / −26,6 %**. Gegenüber
AP 11.3 / 11.4 sind es **−121 / −10,7 %**. Das PersonViewModel
sinkt gegenüber V1 um −104 / −42,4 % und gegenüber dem bisherigen
Entwurf um −16 / −10,2 %. Adapter und Screen wachsen zusammen
gegenüber AP 11.3 / 11.4 um neun Codezeilen. Das Scaffold, der
SnackbarHost und die Insets gehören dadurch wieder in dieselbe
Schicht wie im People-Feature. Gegenüber V1 sinkt ihr gemeinsamer
Umfang von 343 auf 324 Zeilen.

| Struktur | V1 | AP 11.3 / 11.4 | AP 11.5a |
| --- | ---: | ---: | ---: |
| Klassendeklarationen im App-Messumfang | 25 | 19 | 18 |
| Interfaces im App-Messumfang | 7 | 5 | 5 |
| Konkrete Editor-Zustände | 6 | 5 | 5 |
| Injizierte Abhängigkeiten des PersonViewModels ohne Entry-ID | 8 | 6 | 6 |
| Koin-Bindings der lokalen Module | 17 | 16 | 14 |
| Koin-Bindings einschließlich eingebundener Shared-Module | 22 | 17 | 19 |
| `try` im PersonViewModel | 4 | 2 | 0 |
| `try` im App-Messumfang | 7 | 3 | 0 |
| `catch` im PersonViewModel | 6 | 0 | 0 |
| `catch` im App-Messumfang | 12 | 1 | 0 |
| `finally` im PersonViewModel | 2 | 2 | 0 |
| `finally` im App-Messumfang | 2 | 2 | 0 |
| `ensureActive` im PersonViewModel | 11 | 5 | 0 |
| `ensureActive` im App-Messumfang | 17 | 8 | 1 |
| `UNDISPATCHED` im PersonViewModel | 3 | 2 | 0 |
| `UNDISPATCHED` im App-Messumfang | 3 | 2 | 0 |

Die Zählung umfasst verschachtelte Klassen und Interfaces. Enum
und Data Class zählen als Klassen. Objects und Companion Objects
zählen hier nicht als Klassen. Gegenüber V1 entfallen neun
Klassendeklarationen und zwei Interfaces. Die flache `EditorMode`-Enum
und `Saved` kommen hinzu. Der Netto-Rückgang beträgt sieben Klassen
und zwei Interfaces. Gegenüber dem bisherigen Entwurf entfällt
eine weitere Klasse. Der Pilot verwendet vier bereits vorhandene
Storage-/MediaStore-Bindings einschließlich der ungenutzten
Session-Factory und ein Utilities-Binding aus Shared. Das erklärt
die höhere Gesamtsumme der Bindings gegenüber AP 11.3 / 11.4.

| Perspektive | V1 | AP 11.3 / 11.4 | AP 11.5a |
| --- | ---: | ---: | ---: |
| App | 1.376 | 1.131 | 1.010 |
| App und betroffene Shared-Dateien während des Übergangs | 2.267 | 2.022 | 1.901 |
| App und betroffene Shared-Dateien nach Migration aller Session-Verbraucher (Prognose) | 2.267 | 1.829 | 1.708 |

Die 21 vermessenen Shared-Dateien enthalten in der Übergangsphase
weiterhin **891 Kotlin-Codezeilen**. Der Messumfang umfasst
Storage, Picker, Anzeige, Session und die eingebundenen Module.
Shared Navigation und der EffectDispatcher bleiben außerhalb
dieser Vergleichssumme. Erst wenn alle Session-Verbraucher
umgestellt sind, können 185 Zeilen in sechs Session-Dateien und
acht Zeilen in der bestehenden Modul-Factory entfallen.
Die Prognose enthält keine geschätzten Änderungen in anderen Apps.

PersonViewModel (141), PeopleViewModel (94) und AppNavigation (100)
liegen im jeweiligen Orientierungsbereich. PersonUiState (9) und
PersonRepository (28) liegen darunter. Der kleine UiState enthält
den Darstellungszustand und das Formular. Die Row-Checks kommen aus
Shared. Der App-Messumfang hatte in AP 11.5a ein `ensureActive()` unmittelbar vor Delete enthalten.
Die abschließende Freigabe für AP 11.6 streicht diese Prüfung.
Die Messwerte in den Tabellen dokumentieren AP 11.5a vor den
abschließenden Anpassungen aus AP 11.6.

## 13. Teststrategie für A5_01

Nach AP 11.7s umfasst A5_01 19 Kurstests (16 Unit, 3 Android) und
24 Validierungstests (18 Unit, 6 Android). Die Kurstests zeigen Formular-Mapping, Validierung,
Room-Zugriffe, Result-Verarbeitung, Bildimport, Compose und Navigation.
`createThenCancelReturnsToList` prüft an der App-Navigation die Rückkehr
zur Liste und die unveränderte Anzahl der Room-Datensätze.

Die Validierungstests liegen in den `validation`-Paketen. Sie decken Seed,
DAO und Repository-Verträge, Listenprojektion und Retry ab. Im Editor
prüfen sie den Save-Snapshot, doppelte Writes, Cancel, den laufenden
Bildimport und den Erhalt der gespeicherten Bildreferenz. Die Android-Tests
prüfen Save, System Back, Ladefehler mit Retry, Löschbestätigung und
Restoration mit den echten App-Keys. `failedConfirmRemove_emitsErrorAndKeepsPerson`
bleibt als eigenständige Prüfung des Löschfehlers erhalten.

AP 11.7a entfernt 32 redundante Tests oder Tests harmloser Grenzfälle.
Die vollständige Zuordnung steht im [Prüfbericht AP 11.7](TechnicalReview_AP11_7_ger.md).
AP 11.7s verlagert sechs Prüfziele. Die Shared-Nachfolger bestanden,
bevor die zugehörigen Prüfungen aus A5_01 entfernt wurden.

| Bisheriger Test in A5_01 | Shared-Nachfolger |
| --- | --- |
| `updateAndRemove_unexpectedRowCounts_returnFailures` | `CheckDataRowsTest.checkUpdatedAndCheckDeletedRequireExactlyOneRow` |
| `create_invalidRowId_returnsFailure` | `CheckDataRowsTest.checkInsertedAcceptsRowIdAndRejectsFailedInsert` |
| `systemBackAtRootExitsWithoutRemovingTheListRoot` | `SingleNavDisplayTest.systemBackAtRootFinishesActivityAndKeepsRoot` |
| `swipeStartToEnd_callsDetail` | `SwipeCardTest.swipeStartToEnd_callsDetail` |
| `swipeEndToStart_callsDelete` | `SwipeCardTest.swipeEndToStart_callsDelete` |
| `restoredAnimatedItem_doesNotDeleteAgainWithoutNewSwipe` | `SwipeCardTest.restoredAnimatedItem_doesNotDeleteAgainWithoutNewSwipe` |

Die Repository-Tests in A5_01 prüfen weiterhin erfolgreiche Writes,
DAO-Fehler als `Result.failure`, Cancellation und fehlende Datensätze.
Der technische Vertrag der Row-Checks wird direkt in Shared geprüft.

`ResultOfTest` prüft vier Verträge direkt:

- `returnsSuccessForSuccessfulOperation` prüft den Wert in `Result.success`.
- `returnsFailureForExpectedException` prüft die ursprüngliche Fehlerursache.
- `propagatesCancellationException` prüft, dass dieselbe Exception weiterläuft.
- `mapsExceptionToResultFailure` prüft die Eingabe des Mappers und die
  gemappte Fehlerursache.

Der Debug-Build war erfolgreich. Alle vier Suites wurden erneut ausgeführt.
Die XML-Berichte weisen keine Fehler und keine übersprungenen Tests aus.
Die Android-Tests liefen auf dem Pixel_10.

| Testsuite | Vor AP 11.7s | Bestanden nach AP 11.7s |
| --- | ---: | ---: |
| Shared Unit | 203 | 209 |
| Shared Android | 55 | 59 |
| A5_01 Unit | 36 | 34 |
| A5_01 Android | 13 | 9 |

## 14. Didaktische Bewertung

Load, Edit, Save und Cancel lassen sich an einer Quelle verfolgen.
StateFlow enthält Rohwerte und die aktuelle Bildreferenz. Die Modus-
Enum beantwortet, welche Aktion möglich ist. Der Abschluss-Guard
hat nur eine Entscheidung pro Visit. Result beschreibt das
Operationsergebnis. Cancellation beschreibt die Lebensdauer der
Coroutine. Das DAO und der Flow machen den Unterschied zwischen
Einzelzugriff und Listenprojektion sichtbar. Der ViewModel-Write
verwendet keine Navigationstechnik.

Studierende implementieren Formular-Intents, die Verarbeitung
von Result und den Übergang von UiState zu Write. Sie verbinden
die Liste mit dem getrennten ReadModel. Der PersonAdapter besitzt
das Scaffold und bindet Picker und Navigation ein. Der PersonScreen
übersetzt UiState in Darstellung. Picker, FileProvider, Storage,
Effect-Versand und Single Navigation stehen als Infrastruktur bereit.

| Dauer | Lehrablauf |
| --- | --- |
| 2 min | Screen-Intent auslösen und die StateFlow-Änderung verfolgen. |
| 2 min | Load mit Success(Person), Success(null) und Failure zeigen. |
| 2 min | Aus Galerie oder Kamera einen Pfad übernehmen. Die Bedeutung von ImportingImage zeigen. |
| 2 min | Normalisieren, Snapshot, Save und reaktive Liste zusammen ausführen. |
| 2 min | Cancel und System Back am Adapter verfolgen. Den unveränderten Stand in Room kontrollieren. |

## Bewusst akzeptierte Einschränkungen des Piloten

- Nicht referenzierte Bilddateien bleiben erhalten.
- Während Loading kann der wiederhergestellte Editor ein Kameraergebnis verwerfen.
- Nach Process Death stellt der Editor ungespeicherte Formulardaten nicht wieder her.
- Ein auslaufender Editor kann seinen internen UiState noch kurz verändern.

## 15. Offene Architekturentscheidungen und Risiken

Für den lokalen Pilot sind die Architekturentscheidungen getroffen.
Die Builds und Tests von AP 11.7a prüfen den Pilot einschließlich
der Navigation auf dem Pixel_10. Aus einem abgebrochenen
Write folgt keine sichere Aussage über den gespeicherten Stand.
Eine neu geöffnete Ansicht lädt den aktuellen Room-Datensatz.

Die Kurslösung akzeptiert unreferenzierte lokale Dateien und
kurze Änderungen eines auslaufenden Editors. Nach Process Death
stellt der Host den Visit wieder her. Nicht gespeicherte
Formularwerte sind außerhalb dieses Entwurfs. Ein bestätigtes
Kameraergebnis vor Ready oder nach Ende des Visit kann unreferenziert
liegen bleiben. Die vorhandene technische Picker-Bereinigung
behandelt weiterhin unvollständige Aufnahmen.

Der Upload-Vertrag aus Abschnitt 11 gilt für alle REST-Beispiele.
Ein fehlgeschlagener Teil-Upload löst keinen Datensatz-Write aus.
Unverknüpfte Uploads sind eine bewusst akzeptierte Folge.

## 16. Umsetzungsempfehlung für AP 11.6

Mit Bernds Freigabe setzt AP 11.6 den A5_01-Pilot
in drei Schritten um. Zuerst Repository, Delete per ID und Koin
angleichen. Dann die fünf Editor-Modi, den direkten Storage-Import
und den Abschluss-Guard einführen. Danach Adapter, Screen und
AppNavigation gemeinsam anbinden. Das reaktive Room-ReadModel
bleibt in allen Schritten erhalten.

AP 11.6a ergänzte die Kurstests. AP 11.7 prüfte Result,
Cancellation, Room-Referenzen und System Back im echten Host.
AP 11.7k hat Kommentare, READMEs und Lehrmaterialien konsolidiert. AP 11.8
hat die PeopleApi umgestellt, AP 11.9 A5_10
und AP 11.10 A4_01. UsedCars folgt später.

AP 11.7a hat den Debug-Build und alle drei Testsuiten erneut ausgeführt.
Bestanden sind 36 Pilot-Unit-Tests, 13 Pilot-Android-Tests auf dem Pixel_10
und 203 Shared-Unit-Tests. Die XML-Berichte weisen keine Fehler und keine
übersprungenen Tests aus. Der Pilot liegt Bernd zur endgültigen Freigabe vor.
