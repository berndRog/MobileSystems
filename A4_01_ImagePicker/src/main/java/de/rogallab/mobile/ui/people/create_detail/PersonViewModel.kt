package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.people.PersonValidator
import de.rogallab.mobile.ui.people.normalized
import de.rogallab.mobile.ui.people.toNullableInput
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

   // Meldungen über denselben Delegate vorbereiten, den IEffectSource bereitstellt.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null
   // Weitere Aktionen blockieren, bis die Navigation den Closing-Effect verarbeitet.
   private var _isClosing = false

   // Eine neue Person startet mit leerem Formular; eine vorhandene wird zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   fun onIntent(intent: PersonIntent) {
      // Text- und Auswahländerungen bleiben während der Bildverarbeitung möglich.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is PersonIntent.FirstNameChange ||
            intent is PersonIntent.LastNameChange ||
            intent is PersonIntent.EmailChange ||
            intent is PersonIntent.PhoneChange)) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)
         PersonIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // Retry wird durch isLoading geschützt; das ViewModel bearbeitet stets die ursprüngliche ID.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      viewModelScope.launch {
         delay(_timing.delayRead)

         // Erwartete Fehler kommen als Result; unerwartete Exceptions werden in A5 behandelt.
         _repository.findById(id)
            .onSuccess { person ->
               currentCoroutineContext().ensureActive()
               if (_isClosing) return@onSuccess
               if (person == null) {
                  _stateFlow.update {
                     it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                        _stringProvider.getString(R.string.error_person_not_found)))
                  }
               } else {
                  _images.start(listOfNotNull(person.imagePath))
                  _stateFlow.update {
                     it.copy(person = person, isLoading = false, loadFailure = null)
                  }
               }
            }
            .onFailure { error ->
               // Cancellation ist Kontrollfluss, kein anzuzeigender fachlicher Fehler.
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               if (_isClosing) return@onFailure
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                     _stringProvider.getString(R.string.error_person_load)))
               }
            }
      }
   }

   // Jede Eingabe explizit im Person-State aktualisieren.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(email = email.toNullableInput()))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(phone = phone.toNullableInput()))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(imagePath = imagePath))
      }
   }

   // Alle Bildeinstiege laufen wie die übrigen UI-Intents auf Main.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   private fun changeImages(operation: suspend () -> Result<ImageChange>) {
      if (!beginImageChange()) return
      val job = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         currentCoroutineContext().ensureActive()
         operation()
            .onSuccess { change ->
               currentCoroutineContext().ensureActive()
               change.paths?.let { paths -> changeImagePath(paths.firstOrNull()) }
               if (change.failedImports > 0) {
                  _effects.showError(SharedR.string.error_image_save)
               }
            }
            .onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               _effects.showError(SharedR.string.error_image_save, error)
            }
      }
      // Außerhalb des Bodys registrieren, auch wenn der Job bereits abgeschlossen ist.
      // Nur dieses atomare State-Update gibt den Guard frei; kein Datei-Cleanup an dieser Stelle.
      job.invokeOnCompletion {
         _stateFlow.update { it.copy(isEditingImages = false) }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // rejectCamera protokolliert seinen Cleanup-Fehler bereits in Shared.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.person.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Den normalisierten Stand auch bei fehlgeschlagener Validierung veröffentlichen.
      val personToSave = state.person.normalized()
      _stateFlow.update { it.copy(person = personToSave) }

      // Vor dem Repository-Zugriff die vollständige Entität validieren.
      val error = _validator.validatePerson(personToSave)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }

      // Weitere Schreiboperationen unmittelbar nach erfolgreicher Validierung blockieren.
      _stateFlow.update { it.copy(isSaving = true) }

      val job = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         currentCoroutineContext().ensureActive()
         delay(_timing.delayWrite)
         val result =
            if (_isNew) _personUcCreate(personToSave)
            else _personUcUpdate(personToSave)

         result
            .onSuccess {
               currentCoroutineContext().ensureActive()
               _isClosing = true
               // Bestätigung und Navigation in dieser Save-Coroutine belassen.
               _effects.showMessage(R.string.message_person_saved, personToSave.fullName)
               _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
            }
            .onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               _effects.showError(R.string.error_person_save, error)
            }
      }
      // Auch nach Abbruch wird der Guard bei Abschluss freigegeben.
      // Hier keine Coroutine starten: Der ViewModel-Scope könnte bereits abgebrochen sein.
      job.invokeOnCompletion {
         _stateFlow.update { it.copy(isSaving = false) }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Nach akzeptiertem Cancel darf Save nicht mit der ausstehenden Navigation konkurrieren.
      _isClosing = true
      viewModelScope.launch {
         _images.discard()
            .onSuccess {
               currentCoroutineContext().ensureActive()
               _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
            }
            .onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Ein erwarteter Bereinigungsfehler erlaubt einen weiteren Cancel-Versuch.
               _isClosing = false
               _effects.showError(SharedR.string.error_image_save, error)
            }
      }
   }

   companion object {
      private const val TAG = "<-PersonViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - EffectDispatcher bereitet Meldungen auf und versendet typisierte Effects
 *   über den bestehenden EffectDelegate. Ladefehler bleiben im UiState.
 * - launchShowError startet den Versand aus einem Intent oder der Validierung.
 *   showError, showMessage und emit verwenden die bereits laufende Coroutine.
 *   Speicherbestätigung und Rücknavigation bleiben dadurch sequenziell.
 * - Bildoperationen behalten ihren UNDISPATCHED-Start und ihre Guards.
 *   Der ImageEditDelegate verwaltet weiterhin Import, Ersetzen und Cleanup;
 *   die Use Cases persistieren vor dem Image-Commit. Cancel verwirft die Session.
 * - Completion-Handler setzen ausschließlich isSaving und isEditingImages
 *   zurück. Sie versenden keine Effects und führen keine Dateioperationen aus.
 * - Cancellation und _isClosing verhindern verspätete Zustandsänderungen.
 *   Erwartete Fehler werden mit onSuccess und onFailure verarbeitet;
 *   die umfassende Behandlung unerwarteter Exceptions folgt in Kapitel 5.
 *
 * Lernziele:
 * - Meldungsaufbereitung, Effect-Transport und fachliche Ablaufsteuerung trennen.
 * - Suspendierenden Versand und launch-Aufrufe passend zum Kontext verwenden.
 * - Bild-Session und Coroutine-Lebensdauer beim Meldungsversand erhalten.
 */
