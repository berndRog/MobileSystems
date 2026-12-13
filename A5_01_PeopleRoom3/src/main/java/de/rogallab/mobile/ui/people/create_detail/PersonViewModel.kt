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
 * Verwaltet das bearbeitbare Personenformular, Ladeergebnis und koordinierte Save-/Cancel-Aktionen.
 * Der Adapter sendet Intents; Use Cases speichern Stände und committen die gemeinsame Bildsession.
 * Persistente Ladefehler bleiben im UiState; flüchtiges Feedback verwendet typisierte Effects.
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

   // Meldungen vorbereiten, ohne Coroutine oder Effect-Transport der Operation zu ändern.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )
   // Weitere Aktionen blockieren, bis die Navigation den Closing-Effect verarbeitet.
   private var _isClosing = false

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Eine neue Person startet mit leerem Formular; eine vorhandene wird zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()



   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   // UI-Callbacks und Picker-Handler verwenden diesen einzigen fachlichen Action-Einstieg.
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

   // Ladeguard vor dem Start setzen, damit wiederholte Retry-Intents nicht überlappen.
   // Fehlende Zeile wird NotFound; eine Exception wird Failed, ohne Fehler-Effect.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Nach Abbruch dieses Collectors eintreffende Emissionen ignorieren.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (person == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = PersonLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_person_not_found)))
               }
            } else {
               _images.start(listOfNotNull(person.imagePath))
               _stateFlow.update {
                  it.copy(form = person.toPersonForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         }
         catch (e: CancellationException) { throw e }
         catch (e: Exception) {
            // Sicherstellen, dass die Coroutine noch aktiv ist.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_person_load)))
            }
         }
      }
   }

   // Rohe Eingaben unverändert speichern; Normalisierung erfolgt bei Save.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(lastName = lastName))
      }

   private fun changeEmail(email: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(email = email))
      }

   private fun changePhone(phone: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(phone = phone))
      }

   private fun changeImagePath(imagePath: String?) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePath = imagePath))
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

   // Der Delegate verwaltet Dateiübernahme und Auswahländerungen; nur zurückgegebene Pfade veröffentlichen.
   // UNDISPATCHED betritt try/finally sofort, damit das Busy-Flag stets freigegeben wird.
   private fun changeImages(
      operation: suspend () -> Result<ImageChange>
   ) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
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
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         } finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann nach Save, Cancel oder einer weiteren Bildoperation eintreffen.
   // Über den Delegate ablehnen, damit eine nicht übernommene Datei ohne Formularänderung bereinigt wird.
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert bereits Bereinigungsfehler nach abgewiesenen Kameraergebnissen.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   // Das Entfernen eines Originals ändert jetzt die Auswahl; seine physische Löschung wartet auf Commit.
   private fun removeImage(path: String?) {
      val imagePath = path ?: _stateFlow.value.form.imagePath ?: return
      changeImages { _images.remove(imagePath) }
   }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Zuerst in UiState normalisieren, diesen Wert validieren und dann auf einen Domain-Stand abbilden.
      // Spätere Operationen verwenden diesen Stand statt erneut veränderbaren Editor-State zu lesen.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Den Versuch synchron markieren, bevor die Coroutine eingeplant werden kann.
      _stateFlow.update { it.copy(isSaving = true) }
      // try/finally sofort betreten, auch wenn der Scope vor dem Dispatch abgebrochen wird.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _personUcCreate(person)
               else _personUcUpdate(person)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            // Beide Effects sequenziell in der Save-Coroutine senden.
            _effects.showMessage(R.string.message_person_saved, person.fullName)
            _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            _effects.showError(R.string.error_person_save, e)
         } finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   // Neu gewählte Dateien vor der Navigation verwerfen; Originale gehören dem Speicher.
   // Ein akzeptiertes Closing blockiert weitere Actions während der Navigationseffect-Verarbeitung.
   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Nach akzeptiertem Cancel darf Save nicht mit der ausstehenden Navigation konkurrieren.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, e)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PersonViewModel verbindet Intents mit Formularzustand und Anwendungsoperationen.
 * Rohwerte bleiben während der Eingabe erhalten, etwa der Zwischenstand "Anna ".
 * Save übernimmt die normalisierte Form in den UiState, validiert sie und erstellt
 * erst danach den unveränderlichen Domain-Snapshot für Create oder Update.
 *
 * Die Bildsession merkt sich Originale und aktuelle Auswahl. Das Delegate
 * koordiniert Import und Kameraergebnisse; der Use Case persistiert vor Commit.
 * Cancel verwirft die Session vor dem NavigateBack-Effect.
 *
 * isSaving und isEditingImages machen Arbeit sichtbar und sperren konkurrierende
 * Aktionen. Der Closing-Guard schützt den Übergang zur Navigation. Ein verspätetes
 * Kameraergebnis wird über das Delegate abgewiesen statt ins Formular übernommen.
 *
 * NotFound und Failed sind persistente Ladezustände. Retry lädt dieselbe ID;
 * eine neue Person startet ohne Datenbank-Lesezugriff.
 *
 * EffectDispatcher löst Meldungen auf und protokolliert übergebene Ursachen.
 * Save sendet Erfolgsmeldung und Navigation nacheinander. Cancellation wird
 * weitergegeben; ensureActive prüft Abbruch vor Zustands- und Erfolgsverarbeitung.
 */
