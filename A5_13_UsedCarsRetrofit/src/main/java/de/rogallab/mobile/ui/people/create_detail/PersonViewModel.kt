package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.ui.common.EditorMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class PersonViewModel(
   personId: String?,
   private val repository: IPersonRepository,
   private val carReadModel: ICarReadModel,
   private val storage: IImageFileStorage,
   private val strings: IStringProvider,
   private val validator: PersonValidator,
   effectDelegate: EffectDelegate<PersonEffect>,
   private val savePerson: PersonUcSave,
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
      // Nur beim Update lädt der Editor zuerst die Person vom Server.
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
         PersonIntent.CarsRequested -> loadCars(checkNotNull(id))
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
      // Eine neue Person hat noch keine Autos.
      PersonIntent.CarsRequested -> current.mode == EditorMode.Ready &&
         !current.isNew && !current.isCarsLoading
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
            val fallback = strings.getString(R.string.error_person_load)
            failLoad(PersonLoadFailure.Failed(it.userMessageOr(fallback, strings)))
         }
      }
   }

   // Die Autos kommen bei jedem Antippen neu vom Server. Nach einem
   // Fehler versucht es ein zweites Antippen erneut.
   private fun loadCars(id: String) {
      // isCarsLoading wechselt vor launch. Ein zweiter Intent sieht es sofort.
      state.update { it.copy(isCarsLoading = true) }
      viewModelScope.launch {
         carReadModel.findBySellerId(id).onSuccess { cars ->
            state.update { it.copy(cars = cars, isCarsLoading = false) }
            // Nach Cancel oder während Save öffnet sich kein BottomSheet.
            // Sonst erschiene es verspätet, wenn Save scheitert.
            if (!isFinished && state.value.mode == EditorMode.Ready) {
               effectsOut.emit(PersonEffect.ShowCars)
            }
         }.onFailure {
            state.update { it.copy(isCarsLoading = false) }
            if (!isFinished) {
               val fallback = strings.getString(R.string.error_cars_load)
               effectsOut.showError(it.userMessageOr(fallback, strings), it)
            }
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
         // Der Use Case lädt ein lokales Bild hoch und speichert danach
         // die Person.
         val result = savePerson(person = person, isNew = current.isNew)
         result.onSuccess {
            isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            effectsOut.emit(PersonEffect.Saved(person.fullName))
         }.onFailure {
            setMode(EditorMode.Ready)
            val fallback = strings.getString(R.string.error_person_save)
            effectsOut.showError(it.userMessageOr(fallback, strings), it)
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
 * Repository, Use Case und Storage liefern ein Result. onSuccess und onFailure
 * behandeln beide Fälle direkt am Aufruf. Cancellation ist kein Fehler. Sie
 * beendet die Coroutine und erreicht keinen der beiden Zweige.
 *
 * Save läuft in einer festen Reihenfolge: aufbereiten, prüfen, sperren,
 * schreiben. Nur ein Erfolg schließt den Editor. Nach einem Fehler bleibt das
 * Formular erhalten.
 *
 * Das Formular hält nur den Bildpfad. Erst Save lädt ein lokales Bild hoch
 * und speichert die Person auf dem Server. Danach löscht der Use Case die
 * lokale Datei. Cancel ändert nichts. Eine schon gewählte Datei bleibt dann
 * liegen. Das nimmt dieses Projekt bewusst in Kauf.
 *
 * Die Autos einer Person lädt erst ein Klick. Sie stehen im UiState und nicht
 * im Formular, denn Save ändert sie nicht. ShowCars öffnet das Bottom Sheet
 * einmalig.
 *
 * Lernziele
 * - Sie können Intents, UiState, Effects und Result in einem ViewModel
 *   verbinden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 * - Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.
 */
