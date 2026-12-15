package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.R as SharedR

/**
 * Verwaltet das Formular einer Person sowie Laden, Speichern und Abbrechen.
 * Der Adapter sendet Intents. Die Use Cases speichern den vorbereiteten Wert
 * und übernehmen die gemeinsame Bildauswahl. Ladefehler bleiben im UiState.
 * Einmalige Rückmeldungen laufen über typisierte Effects.
 */
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _images: IImageEditDelegate,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Der Dispatcher erzeugt Meldungs-Effects im Scope des ViewModels.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _personId = personId?.toNullableInput()
   private val _stateFlow = MutableStateFlow(
      if (_personId == null) PersonUiState()
      else PersonUiState(isNew = false, mode = EditorMode.Loading),
   )
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_personId == null) _images.start(emptyList())
      else loadPerson(_personId)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen über denselben Einstieg.
   fun onIntent(intent: PersonIntent) {
      val mode = _stateFlow.value.mode
      if (!isAllowed(intent, mode)) return

      when (intent) {
         is PersonIntent.FirstNameChange ->
            updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange ->
            updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange ->
            updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange ->
            updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath, mode)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad -> loadPerson(checkNotNull(_personId))
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel(mode as EditorMode.Closable)
      }
   }

   private fun isAllowed(
      intent: PersonIntent,
      mode: EditorMode,
   ): Boolean = when (intent) {
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> mode == EditorMode.Ready ||
         mode == EditorMode.EditingImage

      is PersonIntent.GalleryImageSelected,
      is PersonIntent.RemoveImage,
      PersonIntent.Save -> mode == EditorMode.Ready

      // Auch abgelehnte Kameraergebnisse müssen das Delegate erreichen.
      is PersonIntent.CameraImageTaken -> true
      is PersonIntent.ImageFailed -> mode !is EditorMode.Closing
      PersonIntent.RetryLoad -> mode is EditorMode.LoadFailed &&
         mode.failure is PersonLoadFailure.Failed
      PersonIntent.Cancel -> mode is EditorMode.Closable
   }

   // Loading wird vor dem Start gesetzt und sperrt überlappende Retries.
   private fun loadPerson(id: String) {
      setMode(EditorMode.Loading)

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Ein inzwischen geschlossener Editor übernimmt kein Ladeergebnis.
            currentCoroutineContext().ensureActive()
            if (_stateFlow.value.mode != EditorMode.Loading) return@launch
            if (person == null) {
               val failure = PersonLoadFailure.NotFound(
                  _stringProvider.getString(R.string.error_person_not_found),
               )
               setMode(EditorMode.LoadFailed(failure))
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(), mode = EditorMode.Ready)
               }
            }
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            if (_stateFlow.value.mode != EditorMode.Loading) return@launch
            val failure = PersonLoadFailure.Failed(
               _stringProvider.getString(R.string.error_person_load),
            )
            setMode(EditorMode.LoadFailed(failure))
         }
      }
   }

   private fun updateForm(
      change: (PersonForm) -> PersonForm,
   ) {
      _stateFlow.update { state ->
         state.copy(form = change(state.form))
      }
   }

   private fun setMode(mode: EditorMode) {
      _stateFlow.update { it.copy(mode = mode) }
   }

   private fun returnToReadyAfter(operationMode: EditorMode) {
      _stateFlow.update { state ->
         if (state.mode == operationMode) state.copy(mode = EditorMode.Ready)
         else state
      }
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally gibt den Modus EditingImage wieder frei.
   private fun changeImages(
      operation: suspend () -> Result<ImageChange>,
   ) {
      setMode(EditorMode.EditingImage)
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  if (_stateFlow.value.mode != EditorMode.EditingImage) return@onSuccess
                  change.paths?.let { paths ->
                     updateForm { it.copy(imagePath = paths.firstOrNull()) }
                  }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         }
         finally {
            returnToReadyAfter(EditorMode.EditingImage)
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(
      path: String,
      mode: EditorMode,
   ) {
      if (mode != EditorMode.Ready) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (_stateFlow.value.mode !is EditorMode.Closing) {
                  _effects.showError(SharedR.string.error_image_save)
               }
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   // Ein abgewähltes Original bleibt bis zum erfolgreichen Speichern
   // als Datei erhalten.
   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      updateForm { form }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      setMode(EditorMode.Saving)
      // UNDISPATCHED betritt den try-Block sofort. finally gibt Saving auch
      // bei Abbruch frei.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (state.isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            setMode(EditorMode.Closing(from = EditorMode.Ready))
            // Die Speicher-Coroutine sendet die Meldung vor
            // dem Navigations-Effect.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_person_save, exception)
         }
         finally {
            returnToReadyAfter(EditorMode.Saving)
         }
      }
   }

   private fun cancel(from: EditorMode.Closable) {
      setMode(EditorMode.Closing(from = from))
      viewModelScope.launch {
         try {
            // Die Session beginnt erst mit Ready. Discard erhält Originale.
            if (from == EditorMode.Ready) _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            if (from == EditorMode.Ready) setMode(EditorMode.Ready)
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * Der Editor-Zustandsautomat speichert genau einen Ablaufmodus. Die zentrale
 * Intent-Regel entscheidet vor dem Start einer Operation. Der Kamera-Intent
 * durchläuft diese Regel immer, damit das Delegate verspätete Dateien
 * ablehnen und bereinigen kann.
 *
 * Closable typisiert die Ausgangsmodi für Cancel. Closing trägt den zuletzt
 * darstellbaren Zustand. Abgeleitete UiState-Properties zeigen Loading oder
 * den Ladefehler weiterhin an, während der Ablauf bereits geschlossen wird.
 *
 * Rohwerte bleiben bis Save erhalten. Die normalisierte Kopie wird im
 * UiState veröffentlicht, validiert und als Domain-Snapshot persistiert.
 * Der Use Case übernimmt anschließend die Bildsession. Save sendet die
 * Erfolgsmeldung vor der Rücknavigation.
 *
 * Nach Suspension prüfen Lade- und Bildoperationen den aktuellen Modus und
 * den Coroutine-Kontext erneut. Der Eingangs-Guard kann keine späteren
 * Ergebnisse beurteilen. finally setzt ausschließlich die noch laufende
 * Operation auf Ready zurück. Ein erfolgreicher Save bleibt in Closing.
 */
