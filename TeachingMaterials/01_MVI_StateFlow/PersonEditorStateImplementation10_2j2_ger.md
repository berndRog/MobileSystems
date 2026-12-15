# AP 10.2j.2 – Person-Editor V1

## 1. Verbindlicher V0-Referenzstand

Der Tag `editor-v0-accepted-2026-12-15` zeigt auf
`26a9e88b28c0d11e975f2fa75383597f55b64c57`. Vor der Implementierung
wurden ausschließlich die abgenommene Assertion-Korrektur und der
ergänzte Designbericht committet. Commit und Abnahme-Tag wurden nach
`origin` gepusht. Der bisherige Tag `editor-v0-baseline-2026-12-15`
steht weiterhin auf `e8333dbf`.
[Freigegebener Designbericht](PersonEditorStateDesign10_2j1_ger.md)

## 2. Tatsächlich geänderte Dateien

| Datei | Änderung gegenüber dem V0-Abnahme-Tag |
| --- | --- |
| [PersonViewModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt) | Zentrale Intent-Regeln und Übergänge, gemeinsamer Formular-Helper. |
| [PersonUiState.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonUiState.kt) | Ein gespeicherter Modus, abgeleitete Darstellungs- und Busy-Properties. |
| [EditorMode.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/EditorMode.kt) | Neue lokale, typisierte Zustände einschließlich Closable und Closing. |
| [PersonAdapter.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt) | Closing sperrt Toolbar und Fehleraktionen, Back-Handler und Picker bleiben aktiv. |
| [PersonScreen.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt) | Closing sperrt Bild- und Formularbuttons. Die Textfelder bleiben visuell gleich. |
| [PersonEditorIntentMatrixTest.kt](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonEditorIntentMatrixTest.kt) | Neue parametrisierte Matrix und gezielte Übergangstests. |
| [PersonEditorClosingTest.kt](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/PersonEditorClosingTest.kt) | Vier neue Gerätetests für Closing und System Back. |
| [PersonEditorStateDesign10_2j1_ger.md](PersonEditorStateDesign10_2j1_ger.md) | BackHandler-Regel präzisiert. Historische Ergebnisse und Entscheidungen erhalten. |
| `PersonEditorStateImplementation10_2j2_ger.md` | Dieser Implementierungs- und Abnahmebericht. |

## 3. Vollständiger PersonViewModel-Quellcode

### V0 aus dem Abnahme-Tag

~~~kotlin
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
   // Der Closing-Guard sperrt weitere Aktionen nach einem
   // akzeptierten Abschluss.
   private var _isClosing = false

   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Ein Editor zum Erstellen einer Person (Create)
   // beginnt mit einem leeren Formular.
   // Beim Bearbeiten einer person (Update) wird die Person zuerst geladen.
   private val _initialState =
      if (_isNew) PersonUiState(form = PersonForm(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // PersonUiStateFlow
   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   init {
      if (_isNew) _images.start(emptyList())
      else loadPerson(_personId!!)
   }

   // Eingaben der UI und Ergebnisse der Picker laufen
   // über denselben Intent-Einstieg.
   fun onIntent(intent: PersonIntent) {
      // Die Bildbearbeitung allein sperrt Text- und Auswahländerungen nicht.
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

   // isLoading wird vor dem Start der Coroutine gesetzt und sperrt
   // überlappende Retry-Aufrufe.
   // Fehlt die Zeile, entsteht NotFound. Ladefehler werden als Failed
   // im UiState abgelegt.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }

      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val person = _repository.findById(id).getOrThrow()

            // Nach Abbruch darf das Ladeergebnis den Editorzustand
            // nicht mehr ändern.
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
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            // Vor der Fehleranzeige erneut prüfen,
            // ob der Ladevorgang noch aktiv ist.
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = PersonLoadFailure.Failed(
                  _stringProvider.getString(R.string.error_person_load)))
            }
         }
      }
   }

   // Das Formular hält bis zu Save die Rohwerte.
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

   // Die Bildaktionen und ihre Guards laufen wie die übrigen
   // Intents auf dem Main Thread.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   // Das Delegate verwaltet die Auswahl. Das ViewModel übernimmt
   // die zurückgegebenen Pfade.
   // UNDISPATCHED beginnt den try-Block vor der ersten Suspension.
   // finally setzt das Busy-Flag zurück.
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
         }
         finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImage(uri: Uri) =
      changeImages { _images.importGallery(listOf(uri)) }

   // Ein Kameraergebnis kann eintreffen, während ein Save,
   // Cancel oder eine Bildaktion läuft.
   // Das Delegate versucht dann, die nicht übernommene Datei zu löschen.
   // Das Formular bleibt unverändert.
   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               currentCoroutineContext().ensureActive()
               // Shared protokolliert den Fehler des Löschversuchs bereits.
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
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
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Die normalisierte Kopie gelangt in den UiState und wird vor dem
      // Domain-Mapping validiert.
      // Der Schreibvorgang verwendet anschließend genau diesen Formularwert.
      val form = state.form.normalized()
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validatePerson(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val person: Person = form.toPerson()

      // Das Busy-Flag wird synchron vor dem Start
      // der Schreib-Coroutine gesetzt.
      _stateFlow.update { it.copy(isSaving = true) }
      // UNDISPATCHED betritt den try-Block sofort, damit finally das Busy-Flag
      // auch bei Abbruch zurücksetzt.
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
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   // Cancel versucht zuerst, die neu hinzugekommenen Dateien zu bereinigen.
   // Originalpfade bleiben erhalten.
   // Ein akzeptierter Abschluss blockiert weitere Aktionen während
   // der angeforderten Rücknavigation.
   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Der Closing-Guard sperrt Save sofort, sobald Cancel angenommen wurde.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            currentCoroutineContext().ensureActive()
            _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
         }
         catch (cancelled: CancellationException) { throw cancelled }
         catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, exception)
         }
      }
   }

   companion object { private const val TAG = "<-PersonViewModel" }
}

/*
 * Didaktik und Lernziele
 *
 * PersonViewModel verbindet Intents mit Formularzustand
 * und Anwendungsoperationen. Rohwerte bleiben während der Eingabe erhalten,
 * etwa der Zwischenstand "Anna ". Save übernimmt die normalisierte Form
 * in den UiState, validiert sie und erstellt erst danach den unveränderlichen
 * Domain-Snapshot für Create oder Update.
 *
 * Die Bildsession merkt sich Originale und aktuelle Auswahl. Das Delegate
 * koordiniert Import und Kameraergebnisse; der Use Case persistiert vor Commit.
 * Cancel verwirft die Session vor dem NavigateBack-Effect.
 *
 * isSaving und isEditingImages machen Arbeit sichtbar und sperren
 * konkurrierende Aktionen. Der Closing-Guard schützt den Übergang
 * zur Navigation. Ein verspätetes Kameraergebnis wird über das Delegate
 * abgewiesen statt ins Formular übernommen.
 *
 * NotFound und Failed sind persistente Ladezustände. Retry lädt dieselbe ID;
 * eine neue Person startet ohne Datenbank-Lesezugriff.
 *
 * EffectDispatcher löst Meldungen auf und protokolliert übergebene Ursachen.
 * Save sendet Erfolgsmeldung und Navigation nacheinander.
 * Cancellation wird weitergegeben; ensureActive prüft
 * Abbruch vor Zustands- und Erfolgsverarbeitung.
 */
~~~


### V1 im Arbeitsbaum

~~~kotlin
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
~~~


## 4. Vollständiger PersonUiState-Quellcode

### V0 aus dem Abnahme-Tag

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Hält Rohwerte, Status laufender Operationen und Ladefehler
 * für die Darstellung. isSaving und isEditingImages steuern die Bedienbarkeit.
 * Das ViewModel prüft diese Flags zusätzlich. Einmalige Meldungen
 * und Navigation werden als Effects übergeben.
 */
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val isLoading: Boolean = false,
   val isSaving: Boolean = false,
   val isEditingImages: Boolean = false,
   val loadFailure: PersonLoadFailure? = null,
)

/*
 * Didaktik und Lernziele
 *
 * UiState beschreibt, was Compose wiederholt darstellen darf.
 * Das Formular und ein Ladefehler bleiben lesbar, während einmalige Meldungen
 * und Navigation über PersonEffect transportiert werden.
 */
~~~


### V1 im Arbeitsbaum

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Hält Formular und Ablaufzustand für die Darstellung. Beim Schließen
 * bleiben Ladeanzeige und Fehler aus dem vorherigen Modus lesbar.
 */
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
) {
   private val displayMode: EditorMode
      get() = when (mode) {
         is EditorMode.Closing -> mode.from
         else -> mode
      }

   val isLoading: Boolean
      get() = displayMode == EditorMode.Loading

   val isSaving: Boolean
      get() = mode == EditorMode.Saving

   val isEditingImages: Boolean
      get() = mode == EditorMode.EditingImage

   val loadFailure: PersonLoadFailure?
      get() = (displayMode as? EditorMode.LoadFailed)?.failure

   val isClosing: Boolean
      get() = mode is EditorMode.Closing
}

/*
 * Didaktik und Lernziele
 *
 * UiState speichert den Ablaufzustand an einer Stelle. Compose liest die
 * abgeleiteten Properties und kann das Formular, Loading oder einen Ladefehler
 * auch nach akzeptiertem Abschluss weiterhin anzeigen. Einmalige Meldungen
 * und Navigation werden weiterhin über PersonEffect transportiert.
 */
~~~


## 5. Vollständiger EditorMode-Quellcode

~~~kotlin
package de.rogallab.mobile.ui.people.create_detail

/**
 * Beschreibt den exklusiven Ablaufzustand des Person-Editors.
 * Beim Schließen bleibt der letzte darstellbare Modus erhalten.
 */
sealed interface EditorMode {

   sealed interface Closable : EditorMode

   data object Loading : Closable

   data class LoadFailed(
      val failure: PersonLoadFailure,
   ) : Closable

   data object Ready : Closable

   data object EditingImage : EditorMode
   data object Saving : EditorMode

   data class Closing(
      val from: Closable,
   ) : EditorMode
}
~~~


## 6. PersonAdapter und PersonScreen

`PersonAdapter` erhält die Lade- und Fehlerdarstellung über die
abgeleiteten Properties und gibt `isClosing` an den Screen weiter.
Toolbar- und Fehleraktionen sind in Closing deaktiviert. Die
Gallery- und Camera-Handler bleiben außerhalb der Darstellungszweige
komponiert und leiten Ergebnisse weiterhin an das ViewModel.
[PersonAdapter](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)

~~~kotlin
                        enabled = !isClosing && !personUiState.isSaving &&
                           !personUiState.isLoading && !imageBusy,
                     Button(enabled = !isClosing && !imageBusy, onClick = {
                     isClosing = isClosing,
~~~


Die Lifecycle-Bindung des Back-Handlers bleibt beim Schließen aktiv.
Ein weiterer Back-Vorgang erreicht höchstens einen Cancel-Intent,
den die zentrale Regel im Closing-Modus ignoriert.
[PersonAdapter](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt)

~~~kotlin
         // Der Handler bleibt während Closing aktiv, damit NavDisplay den
         // Editor nicht vor dem Abschluss von Discard schließen kann.
         NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
            onBackCompleted = {
               if (!imageBusy) viewModel.onIntent(PersonIntent.Cancel)
            },
         )
~~~


`PersonScreen` deaktiviert Bild-, Save- und Cancel-Buttons. Er
verwendet `InputValueString` weiterhin mit denselben Parametern.
Closing löst keine Änderung von Fokus oder Tastatur aus.
[PersonScreen](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt)

~~~kotlin
      // Zeigt den ausgewählten Bildpfad und reicht
      // Bildaktionen an den Adapter weiter.
      ImageSelection(
         fullName = "$firstName $lastName".trim(),
         imagePath = imagePath,
         imageActionsEnabled = imageActionsEnabled && !isClosing &&
            !isLoading && !isSaving && !isEditingImages,
         height = 200.dp,
         onSelectPhoto = onSelectPhoto,
         onTakePhoto = onTakePhoto,
         onRemovePhoto = onRemovePhoto,
      )

      Row(
         modifier = Modifier.fillMaxWidth(),
         horizontalArrangement = Arrangement.spacedBy(
            40.dp,
            Alignment.CenterHorizontally,
         ),
      ) {
         OutlinedButton(
            onClick = onCancel,
            enabled = !isClosing && !isSaving && !isEditingImages,
         ) {
            Text(text = stringResource(R.string.action_cancel))
         }
         Button(
            onClick = onSave,
            enabled = enableSave && !isClosing && !isLoading &&
               !isSaving && !isEditingImages,
         ) {
            Text(text = stringResource(R.string.action_save))
         }
      }
~~~


## 7. Zentraler Intent-Guard

`onIntent` liest den aktuellen Modus einmal und prüft vor der
Weiterleitung jede Intent-Art an derselben Stelle. `CameraImageTaken`
erreicht immer die Verarbeitung des Kameraergebnisses. Nur Ready
übernimmt das Bild. In allen anderen Modi gelangt der Pfad über
Reject ans Delegate. Cancel nimmt den bereits geprüften
`Closable`-Modus mit nach Closing.
[PersonViewModel](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt)

~~~kotlin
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
~~~


Die vier Texteingaben und die Übernahme eines Bildpfads verwenden
`updateForm`. Die Normalisierung, Validierung und der Domain-Snapshot
für Save bleiben erhalten. Die drei freigegebenen Änderungen sind
gesperrte Text-Intents vor Ready, direkter Cancel vor Beginn der
Bildsession und unterdrückte `ImageFailed`-Effects während Closing.

## 8. Quantitativer Vorher-Nachher-Vergleich

Die Messung verwendet dieselbe KotlinLexer-Version 2.5.0 und dieselbe
Zählweise wie AP 10.2j.1. Die Tripel geben physische Zeilen, nichtleere
Textzeilen und Zeilen mit Kotlin-Tokens außerhalb von Kommentaren an.
`EditorMode.kt` ist in V1 neu und vollständig in der Summe enthalten.

| Datei | V0 physisch / nichtleer / Kotlin | V1 physisch / nichtleer / Kotlin |
| --- | ---: | ---: |
| `PersonViewModel.kt` | 349 / 320 / 242 | 324 / 297 / 245 |
| `PersonUiState.kt` | 27 / 24 / 11 | 44 / 36 / 24 |
| `EditorMode.kt` | 0 / 0 / 0 | 25 / 18 / 14 |
| `PersonAdapter.kt` | 288 / 277 / 210 | 291 / 280 / 213 |
| `PersonScreen.kt` | 150 / 142 / 124 | 157 / 149 / 130 |
| **Summe** | **814 / 763 / 587** | **841 / 780 / 626** |

| Strukturmerkmal | V0 | V1 |
| --- | ---: | ---: |
| Gespeicherte Ablauf-Statusfelder in PersonViewModel | 1 | 0 |
| Gespeicherte Ablauf-Statusfelder in PersonUiState | 4 | 1 |
| Weitere unabhängige Ablauf-Statusfelder in EditorMode, Adapter und Screen | 0 | 0 |
| Intent-Eingangsprüfungen im ViewModel | 5 | 1 |
| Accept-/Reject-Entscheid am Eingang der Kameraverarbeitung | 1 | 1 |
| Prüfungen des aktuellen Zustands an asynchronen Ergebnisgrenzen | 4 | 4 |
| `ensureActive()` an Ergebnis- und Fehlergrenzen, ohne die Starts | 9 | 9 |
| `ensureActive()` vor Arbeitsbeginn | 2 | 2 |
| Bedingt abgesicherte Modus-Rücksetzungen in `finally` | 0 | 2 |
| Private Formularaktualisierungsfunktionen | 5 | 1 |
| `try` / `catch` / `finally` im ViewModel | 4 / 6 / 2 | 4 / 6 / 2 |

Als Statusfelder zählen ausschließlich unabhängige Informationen
über den Ablauf. `isNew` beschreibt die Art des Editors.
`LoadFailed.failure` und `Closing.from` sind typisierte Bestandteile
des einen Modus. Die fünf V0-Eingangsprüfungen betreffen Text, Retry,
Bildarbeit, Save und Cancel. Kamera-Routing, Formularvalidierung
und UI-Buttonbedingungen sind separat zu betrachten. Die vier
asynchronen Zustandsprüfungen betreffen Ladeerfolg, Ladefehler,
Bildübernahme und einen Fehler beim Kamera-Reject. Die hier gezählten
ViewModel-Konstruktionen für Intent-Regeln, Ergebnisprüfungen und
Formularaktualisierung kommen in den übrigen vier Dateien nicht vor.

## 9. Nachweis der Intent-Matrix

Der XML-Abgleich hat für jede Kombination aus den zehn Kontexten und
elf Intents genau einen bestandenen Fall nachgewiesen. Die Spalten
stehen für Loading (L), Failed (F), NotFound (NF), Ready (R),
EditingImage (I), Saving (S), Closing(Loading) (CL), Closing(Failed)
(CF), Closing(NotFound) (CN) und Closing(Ready) nach Cancel (CR).

Jede Zelle entspricht einem ausgeführten und bestandenen Fall.
N steht für keine Aktion, T für Textaktualisierung, G für Galerie,
A für Kamera-Accept, R für Kamera-Reject, X für Remove, E für
Fehler-Effect, L für Retry, S für Save und C für Cancel.

| Intent | L | F | NF | R | I | S | CL | CF | CN | CR |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `FirstNameChange` | N | N | N | T | T | N | N | N | N | N |
| `LastNameChange` | N | N | N | T | T | N | N | N | N | N |
| `EmailChange` | N | N | N | T | T | N | N | N | N | N |
| `PhoneChange` | N | N | N | T | T | N | N | N | N | N |
| `GalleryImageSelected` | N | N | N | G | N | N | N | N | N | N |
| `CameraImageTaken` | R | R | R | A | R | R | R | R | R | R |
| `RemoveImage` | N | N | N | X | N | N | N | N | N | N |
| `ImageFailed` | E | E | E | E | E | E | N | N | N | N |
| `RetryLoad` | N | L | N | N | N | N | N | N | N | N |
| `Save` | N | N | N | S | N | N | N | N | N | N |
| `Cancel` | C | C | C | C | N | N | N | N | N | N |

Die elf weiteren Fälle verwenden Closing(Ready) nach erfolgreichem
Save. Damit wurden **121 einzelne Matrixfälle** gemeldet. Die
parametrisierten Tests erzeugen ein frisches ViewModel pro Fall.
Repository und Delegate halten laufende Arbeit an kontrollierten
Gates. Jede Assertion vergleicht den UiState einschließlich
Formular, Sessionstart, Repository- und Delegate-Aufrufe sowie
die neu hinzugekommenen Effects mit dem erwarteten Ablauf.
[Matrix und Übergangstests](../../A5_01_PeopleRoom3/src/test/java/de/rogallab/mobile/ui/people/create_detail/PersonEditorIntentMatrixTest.kt)

Vier weitere Unit-Tests prüfen Save-Erfolg nach `finally`, Fehler und
Cancellation beim Speichern, Ende von EditingImage und Discard einer
bereits initialisierten leeren Session mit Fehler-Rückkehr nach Ready.

## 10. Vollständige technische Testergebnisse

```bash
./gradlew -p A5_01_PeopleRoom3 :assembleDebug --console=plain
./gradlew -p A5_01_PeopleRoom3 :testDebugUnitTest --rerun --console=plain
ANDROID_SERIAL=emulator-5554 ./gradlew -p A5_01_PeopleRoom3 \
   :connectedDebugAndroidTest --rerun --console=plain
```

Der Debug-Build und beide neu ausgeführten Testsuiten waren erfolgreich.
Die Geräteabnahme lief auf dem vorhandenen Pixel_10. Die
Serienkennung `emulator-5554` stammt aus dem Instrumentierungs-XML.

| XML-Auswertung | Ausgeführt | Bestanden | Fehlschläge | Fehler | Übersprungen |
| --- | ---: | ---: | ---: | ---: | ---: |
| Vorbestehende Unit-Tests | 113 | 113 | 0 | 0 | 0 |
| Verbindliche 110 Matrixfälle | 110 | 110 | 0 | 0 | 0 |
| Matrixfälle für Closing nach Save | 11 | 11 | 0 | 0 | 0 |
| Weitere neue Unit-Tests | 4 | 4 | 0 | 0 | 0 |
| **Unit-Tests gesamt** | **238** | **238** | **0** | **0** | **0** |
| Vorbestehende Android-Tests | 20 | 20 | 0 | 0 | 0 |
| Neue Android-Tests | 4 | 4 | 0 | 0 | 0 |
| **Android-Tests gesamt** | **24** | **24** | **0** | **0** | **0** |

Die Unit-Auswertung umfasst 18 XML-Dateien unter
`A5_01_PeopleRoom3/build/test-results/testDebugUnitTest/`.
Die Geräteauswertung stammt aus
`A5_01_PeopleRoom3/build/outputs/androidTest-results/connected/debug/TEST-Pixel_10(AVD) - 17.xml`.
Die bestehenden Testdateien und ihre Assertions stimmen mit dem
V0-Abnahme-Tag überein.

In einem Unit-Probelauf hatte eine neue Assertion
`CancellationException` wegen ihrer Vererbung als gewöhnlichen
`IllegalStateException`-Fehler eingeordnet. Die neue Assertion
unterscheidet beide Fälle jetzt ausdrücklich. Der vollständige
Abnahmelauf oben erfasst die korrigierte Fassung.

## 11. System Back während Closing

`systemBackDuringDiscardKeepsEditorUntilExactlyOnePop` verwendet
den produktiven PersonAdapter, SingleNavigator und SingleNavDisplay.
Cancel wird über den Formularbutton ausgelöst. Ein Gate hält Discard
an und der Test bestätigt `Closing(Ready)`, das sichtbare Formular
und die deaktivierten Aktionen. `Espresso.pressBack()` löst dann
tatsächliches System Back im Host aus. Der Editor bleibt bis zur
Freigabe auf dem Backstack. Die Zähler bestätigen einen
Discard-Aufruf, keinen Host-Fallback und keinen vorzeitigen Pop.

Nach Freigabe enthält der Backstack genau den People-Root. Der Test
beobachtet einen Abschluss-Effect mit `BackReason.Cancel` und einen
erfolgreichen Pop. Drei weitere Gerätetests bestätigen erhaltene
Lade-, Failed- und NotFound-Darstellung, ignorierte späte Ladeergebnisse
sowie die gesperrten Toolbar-, Retry- und Fehleraktionen. Die
bestehenden Predictive-Back-Tests sind Teil der bestandenen Gerätesuite.
[Closing-Gerätetests](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/PersonEditorClosingTest.kt)

## 12. Didaktische Bewertung

Der Modus macht die erlaubten Editoroperationen an einer Stelle
lesbar. Der typisierte Ausgangsmodus in Closing erklärt, warum
Compose Ladeanzeige, Fehler oder Formular weiterhin darstellt,
während der Editor bereits einen Abschluss verarbeitet.
`updateForm` macht sichtbar, welche Rohwerte ein Intent tatsächlich
ändert.

Das ViewModel hat 25 physische Zeilen weniger. Für alle fünf Dateien
zusammen steigen die physischen Zeilen um 27 und die Kotlin-Zeilen
um 39. Darin enthalten sind der neue Modustyp, die abgeleiteten
Properties und die expliziten Closing-Bedingungen. Der didaktische
Gewinn liegt im sichtbaren Übergang von der Intent-Regel zur
Operation. Die asynchronen Ergebnisprüfungen und bedingten
`finally`-Übergänge zeigen daneben, welcher Editor ein Ergebnis
nach einer Suspension noch übernehmen darf.

## 13. Offene Punkte für V2

- Verbindlichkeit der vorhandenen Result-Verträge.
- Vollständige Dokumentation des `IImageEditDelegate`-Vertrags.
- `Throwable` gegenüber `Exception` in `resultOf()`.
- Direkte Tests für `resultOf()`.
- Geworfene Exceptions aus vertragskonformen Komponenten.
- Cancellation innerhalb eines Result.
- Fehler nach erfolgreicher Persistierung.
- Fehler beim anschließenden `ImageEdit.commit()`.
- Retry nach teilweise erfolgreichem Create.
- Trennung von Persistierungsfehlern und Effect-Verarbeitungsfehlern.

## 14. Git-Abschlusskontrolle

`develop/navigation3`, der lokale Remote-Tracking-Branch und der
V0-Abnahme-Tag verweisen auf `26a9e88b`. Der Index ist leer und
`git diff --check` meldet keine Beanstandungen. Die neun in
Abschnitt 2 genannten Dateien bilden den V1-Arbeitsbaumdiff
einschließlich der neuen Dateien. Shared, A4_01, die übrigen
Lehrprojekte, bestehende Tests, Toolchain und `AGENTS.md` sind
unverändert.

`PPT_Folien/` wurde vom Auftraggeber aus dem Arbeitsbaum verschoben.
Der Umzug blieb erhalten. Für V1 gab es keinen Commit, Tag oder Push.
V2 wurde nicht begonnen.
