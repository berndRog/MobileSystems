package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.sanitizeEmailInput
import de.rogallab.mobile.shared.domain.utilities.sanitizePhoneInput
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.ui.people.PersonValidator
import de.rogallab.mobile.ui.people.normalized
import de.rogallab.mobile.ui.people.toNullableInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import de.rogallab.mobile.shared.R as SharedR

class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: PersonValidator,
   private val _imageFileStorage: IImageFileStorage,
   private val _imageEdit: IImageEdit,
   private val _personUcCreate: PersonUcCreate,
   private val _personUcUpdate: PersonUcUpdate,
   private val _effectDelegate: EffectDelegate<PersonEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PersonEffect> by _effectDelegate {

   // Reuse the existing scope and transport; suspend calls preserve effect order.
   private val _effects = EffectDispatcher<PersonEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // A null or blank id means that a new person is being created.
   private val _personId = personId?.toNullableInput()
   private val _isNew = _personId == null

   // Prevent duplicate repository writes while a Save operation is running.
   // This is internal processing state and therefore not part of PersonUiState.
   private var _isSaving = false
   private var _isClosing = false

   // The initial state depends on whether a person is created or edited.
   private val _initialState =
      if (_isNew) PersonUiState(isNew = true, isLoading = false)
      else PersonUiState(isNew = false, isLoading = true)

   // Mutable PersonUiState is kept private inside the ViewModel.
   private val _stateFlow: MutableStateFlow<PersonUiState> =
      MutableStateFlow(_initialState)
   // Exposes the PersonUiState as a read-only StateFlow to the UI.
   val stateFlow: StateFlow<PersonUiState> =
      _stateFlow.asStateFlow()

   // Load the existing person when the ViewModel is detail mode.
   init {
      if (!_isNew) loadPerson(_personId!!)
   }

   // Load failures remain visible until a successful retry or cancellation.
   private fun loadPerson(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      viewModelScope.launch {
         delay(_timing.delayRead)

         _repository.findById(id)
            .onSuccess { person ->
               if (person == null) {
                  val error = _stringProvider.getString(R.string.error_person_not_found)
                  _stateFlow.update {
                     it.copy(loadFailure = PersonLoadFailure.NotFound(error))
                  }
               } else {
                  _imageEdit.start(listOfNotNull(person.imagePath))
                  _stateFlow.update { it.copy(person = person, loadFailure = null) }
               }
            }
            .onFailure { throwable ->
               currentCoroutineContext().ensureActive()
               val fallback = _stringProvider.getString(R.string.error_person_load)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               // Persistent failures are logged once and do not emit an error effect.
               Alog.e(TAG, error, throwable)
               _stateFlow.update {
                  it.copy(loadFailure = PersonLoadFailure.Failed(error))
               }
            }
         _stateFlow.update { it.copy(isLoading = false) }
      }
   }

   // Dispatcher: Single public entry point for all events coming from the UI layer.
   fun onIntent(intent: PersonIntent) {
      if ((_isSaving || _isClosing) &&
         (intent is PersonIntent.FirstNameChange ||
            intent is PersonIntent.LastNameChange ||
            intent is PersonIntent.EmailChange ||
            intent is PersonIntent.PhoneChange)) return

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         is PersonIntent.EmailChange -> changeEmail(intent.email)
         is PersonIntent.PhoneChange -> changePhone(intent.phone)

         // Gallery selection must be copied from media store to app storage.
         is PersonIntent.GalleryImageSelected -> storeGalleryImage(intent.sourceUri)
         // Camera images already arrive as confirmed internal file paths.
         is PersonIntent.CameraImageTaken -> storeCameraImage(intent.imagePath)
         // The same intent is also used when an image is removed with null.
         is PersonIntent.RemoveImage -> removeImage(intent.imagePath)
         // Technical image errors are converted into the common error effect.
         is PersonIntent.ImageFailed -> _effects.launchShowError(intent.message)

         PersonIntent.RetryLoad ->
            if (!_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is PersonLoadFailure.Failed) {
               loadPerson(_personId!!)
            }
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // Update only the first name while keeping all other state values.
   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(firstName = firstName))
      }

   // Update only the last name while keeping all other state values.
   private fun changeLastName(lastName: String) =
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(lastName = lastName))
      }

   // Updates the optional email address while keeping all other state values.
   private fun changeEmail(email: String) {
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(email = email.toNullableInput()))
      }
   }

   // Updates the optional phone number while keeping all other state values.
   private fun changePhone(phone: String) {
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(phone = phone.toNullableInput()))
      }
   }

   // A gallery image initially belongs to the external Photo Picker.
   // Copy it into private app storage before using it in the edit session.
   private fun storeGalleryImage(sourceUri: Uri) {
      viewModelScope.launch {
         // IImageFileStorage performs the technical Uri-to-file operation.
         val imagePath = _imageFileStorage
            .copyImageToAppStorage(sourceUri)
            .getOrElse {
               _effects.showError(SharedR.string.error_image_save, it)
               return@launch
            }
         // From this point on the feature works only with an internal path.
         replaceImage(imagePath)
      }
   }

   // Camera images already arrive as internal paths.
   private fun storeCameraImage(imagePath: String) {
      viewModelScope.launch {
         replaceImage(imagePath)
      }
   }

   // Passing null removes the image from the current edit-session selection.
   private fun removeImage(imagePath: String?) {
      viewModelScope.launch {
         replaceImage(imagePath)
      }
   }

   // Delegate image lifecycle management to IImageEdit.
   private suspend fun replaceImage(imagePath: String?) {

      // Person currently supports one image, while IImageEdit uses List<String>
      //  so that it can also support multi-image entities.
      val images = _imageEdit.replace(listOfNotNull(imagePath))

      // Reflect the resulting edit-session selection in PersonUiState.
      if (_isSaving || _isClosing) return
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(imagePath = images.firstOrNull()))
      }
   }


   // Validate and persist the current person.
   private fun save() {

      // Prevent multiple concurrent save operations.
      if (_isSaving || _stateFlow.value.isLoading ||
         _stateFlow.value.loadFailure != null) return

      // Normalize all form values before validation and persistence.
      var person = _stateFlow.value.person.normalized()



      // Sanitize the email before validation.
      if (person.email != null) {
         val email = sanitizeEmailInput(person.email)
         if (email != person.email) {
            // Show the sanitized value in the UI as well.
            _stateFlow.update { state: PersonUiState ->
               state.copy(person = state.person.copy(email = email))
            }
            person = _stateFlow.value.person.normalized()
         }
      }

      // Sanitize the phone number before validation.
      if (person.phone != null) {
         val phone = sanitizePhoneInput(person.phone)
         if (phone != person.phone) {
            // Show the sanitized value in the UI as well.
            _stateFlow.update { state: PersonUiState ->
               state.copy(person = state.person.copy(phone = phone))
            }
            person = _stateFlow.value.person.normalized()
         }
      }

      // Validate the complete entity before accessing the repository.
      val error = _validator.validatePerson(person)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }

      // Publish the normalized and validated person before saving it.
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = person)
      }

      // Update: save operation is in progress.
      _isSaving = true

      val job = viewModelScope.launch {

         // Delegate the complete save operation to the matching use case.
         delay(_timing.delayWrite)

         val result =
            if (_isNew) _personUcCreate(person)
            else _personUcUpdate(person)

         result
            .onSuccess {
               _isClosing = true
               // First show the success message...
               _effects.showMessage(R.string.message_person_saved, person.fullName)

               // ...and then request reverse navigation with Save semantics.
               _effects.emit(PersonEffect.NavigateBack(BackReason.Save))
            }
            .onFailure { throwable ->
               // A failed repository write must not commit the image session.
               // The original and replacement images therefore remain available
               // so that the user can retry or cancel the edit operation.
               val fallback = _stringProvider.getString(R.string.error_person_save)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }

      }
      // Reset the existing save guard even when effect delivery is cancelled.
      job.invokeOnCompletion {
         _isSaving = false
      }
   }

   // Discard the current edit session and navigate back without saving.
   private fun cancel() {
      if (_isSaving) return
      _isClosing = true
      viewModelScope.launch {

         // Remove only images created during the current edit session.
         // Persisted original images remain untouched.
         _imageEdit.discard()

         // Navigation is emitted only after image cleanup has completed.
         _effects.emit(PersonEffect.NavigateBack(BackReason.Cancel))
      }
   }

   companion object {
      private const val TAG = "<-PersonViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - userMessageOr(...) aus Shared/UI löst klassifizierte Netzwerkfehler über
 *   IStringProvider auf; andere Fehler behalten den fachlichen Fallback.
 * - Persistente Ladefehler bleiben ausschließlich im UiState und werden dort
 *   einmal mit der ursprünglichen Ursache protokolliert, ohne zusätzlichen Effect.
 * - Einmalige Fehler laufen mit lokalisiertem Text und ursprünglichem Throwable
 *   über EffectDispatcher; am Aufrufer werden sie nicht zusätzlich protokolliert.
 *
 * - EffectDispatcher bereitet Meldungen auf und sendet über denselben Delegate.
 *   Persistente Fehler und fachliche Entscheidungen bleiben im ViewModel.
 * - launch-Aufrufe starten Versand aus Intents; showError, showMessage und emit
 *   bleiben im Kontext laufender Operationen und erhalten deren Reihenfolge.
 * - Result-Callbacks, try/catch/finally, Guards und technische Cleanup-Abläufe
 *   bleiben erhalten. Ein Fehler wird am Aufrufer nicht zusätzlich protokolliert.
 *
 * Lernziele:
 * - Meldungsaufbereitung von fachlicher Fehlerbehandlung unterscheiden.
 * - Coroutine-Lebensdauer und sequenziellen Versand typisierter Effects erhalten.
 *
 * - PersonViewModel bleibt der zentrale Zustands- und Intent-Verarbeiter für
 *   die Personenbearbeitung. Der Screen beobachtet weiterhin genau einen
 *   StateFlow<PersonUiState>, während einmalige Meldungen und Navigationen
 *   getrennt über PersonEffect ausgegeben werden.
 *
 * - Alle UI-Ereignisse werden über die öffentliche Methode onIntent(...)
 *   verarbeitet. Die eigentliche Logik bleibt in privaten ViewModel-Funktionen.
 *   Dadurch besitzt das ViewModel weiterhin genau einen klaren Einstiegspunkt
 *   für Events aus der UI.
 *
 * - Die Bildbearbeitung ergänzt den bisherigen Personen-Workflow, ohne einen
 *   zweiten UI-State einzuführen. Das aktuelle Bild bleibt Bestandteil von
 *   PersonUiState und damit des bestehenden unidirektionalen Datenflusses.
 *
 * - Galerie und Kamera liefern dem ViewModel unterschiedliche Ausgangsdaten:
 *
 *      Galerie
 *          -> Content-Uri
 *
 *      Kamera
 *          -> bereits bestätigter interner Dateipfad
 *
 * - Eine Content-Uri aus dem Android Photo Picker darf nicht direkt als
 *   dauerhafte Bildreferenz der Person verwendet werden. Deshalb kopiert
 *   PersonViewModel ein Galerie-Bild zunächst über IImageFileStorage in den
 *   privaten App-Speicher:
 *
 *      GalleryPickerHandlerSingle
 *          -> Uri
 *          -> PersonIntent.GalleryImageSelected
 *          -> PersonViewModel
 *          -> IImageFileStorage.copyImageToAppStorage(...)
 *          -> interner imagePath
 *
 * - Ein Kamera-Bild wurde dagegen bereits durch CameraPickerHandler vorbereitet
 *   und nach erfolgreicher Aufnahme bestätigt. PersonViewModel erhält deshalb
 *   direkt den internen Dateipfad über PersonIntent.CameraImageTaken.
 *
 * - Nach diesem technischen Unterschied werden Galerie- und Kamera-Bilder
 *   wieder gleich behandelt. In beiden Fällen wird der interne Dateipfad an
 *   IImageEdit weitergegeben.
 *
 * - IImageFileStorage und IImageEdit besitzen bewusst unterschiedliche
 *   Verantwortungen:
 *
 *      IImageFileStorage
 *          technische Dateioperationen
 *          Uri in App-Speicher kopieren
 *          Dateien anlegen, bestätigen und löschen
 *
 *      IImageEdit
 *          Lebensdauer der Bilder während einer Edit-Session verwalten
 *          Originalbild merken
 *          Ersatzbild übernehmen
 *          Save und Cancel absichern
 *
 * - PersonViewModel kennt dadurch nicht die einzelnen Löschregeln für alte und
 *   neue Bilder. Diese Logik wird an ImageEdit delegiert.
 *
 * - Beim Laden einer bestehenden Person startet das ViewModel die Edit-Session
 *   mit dem bereits gespeicherten Bild:
 *
 *      Repository
 *          -> Person
 *          -> imagePath
 *          -> IImageEdit.start(...)
 *
 *   Dieses Bild gilt anschließend als Original der laufenden Bearbeitung.
 *
 * - replaceImage(...) bildet die gemeinsame Schnittstelle für Änderungen der
 *   aktuellen Bildauswahl. Für Person wird nur ein Bild verwendet, IImageEdit
 *   arbeitet jedoch bereits mit List<String>. Dadurch kann dieselbe
 *   Infrastruktur später auch für Entitäten mit mehreren Bildern verwendet
 *   werden.
 *
 * - Beim Entfernen eines Bildes wird nicht direkt eine Datei gelöscht.
 *   Das ViewModel übergibt lediglich eine leere Auswahl an IImageEdit.
 *   Der Delegate entscheidet anschließend abhängig von der Edit-Session,
 *   ob eine Datei sofort entfernt werden darf oder bis zum erfolgreichen
 *   Speichern erhalten bleiben muss.
 *
 * - Beim erfolgreichen Speichern gilt folgende Reihenfolge:
 *
 *      Person validieren
 *          -> PersonUcCreate oder PersonUcUpdate
 *          -> Repository.create/update(...)
 *          -> IImageEdit.commit() im Use Case
 *          -> ShowMessage
 *          -> NavigateBack
 *
 * - Das ViewModel entscheidet anhand von isNew, welcher Use Case zur aktuellen
 *   Benutzeraktion gehört. Die Koordination von Room-Repository und
 *   Bild-Session liegt jedoch nicht mehr im ViewModel.
 *
 * - commit() wird im jeweiligen Use Case erst nach erfolgreichem Repository-
 *   Zugriff aufgerufen. Erst dann ist sichergestellt, dass die neue
 *   Bildreferenz dauerhaft gespeichert wurde. Jetzt dürfen nicht mehr
 *   verwendete Originalbilder gelöscht werden.
 *
 * - Schlägt das Speichern fehl, führt der Use Case commit() nicht aus. Dadurch
 *   bleiben sowohl das bisher gespeicherte Originalbild als auch das aktuell
 *   gewählte Ersatzbild erhalten. Der Benutzer kann den Speichervorgang erneut
 *   versuchen oder die Bearbeitung abbrechen.
 *
 * - Beim Abbrechen gilt:
 *
 *      Cancel
 *          -> IImageEdit.discard()
 *          -> neu erzeugte, nicht gespeicherte Bilder löschen
 *          -> ursprüngliche Bilder erhalten
 *          -> NavigateBack
 *
 * - Die Navigation wird auch hier erst nach dem Aufräumen der Edit-Session
 *   ausgelöst. Dadurch bleibt die Bildverwaltung vollständig abgeschlossen,
 *   bevor der PersonScreen verlassen wird.
 *
 * - _isSaving ist bewusst kein Bestandteil von PersonUiState. Die Variable
 *   verhindert lediglich parallele Repository-Schreibvorgänge und wird von
 *   der UI nicht dargestellt. Technischer interner Zustand muss daher nicht
 *   automatisch Teil des beobachtbaren UI-States sein.
 *
 * - Ladefehler bleiben als PersonLoadFailure im PersonUiState sichtbar.
 *   RetryLoad startet nach einem Repository-Fehler einen neuen Versuch;
 *   Validierungs- und Bildfehler bleiben einmalige ShowError-Effects.
 *
 * - Damit bleibt der bekannte Datenfluss erhalten:
 *
 *      PersonScreen
 *          -> Callback
 *
 *      PersonAdapter
 *          -> PersonIntent
 *
 *      PersonViewModel
 *          -> StateFlow<PersonUiState>
 *          -> PersonEffect
 *
 *      PersonAdapter
 *          -> PersonScreen / Snackbar / Navigation
 *
 * Lernziele:
 *
 * - Einen einzigen Intent-Einstiegspunkt im ViewModel verwenden.
 * - Persistent State und einmalige Effects voneinander unterscheiden.
 * - Content-Uri und internen Dateipfad unterscheiden.
 * - Galerie-Bilder vor der weiteren Verarbeitung in den App-Speicher kopieren.
 * - Technische Dateiverwaltung über IImageFileStorage kapseln.
 * - Bild-Lebenszyklen einer Bearbeitung über IImageEdit delegieren.
 * - Original- und Ersatzbilder bei Save und Cancel sicher behandeln.
 * - UI-State-Logik im ViewModel und Anwendungslogik im Use Case unterscheiden.
 * - Use Cases gezielt für zusammengesetzte Operationen einsetzen.
 * - commit() im Use Case erst nach erfolgreichem Repository-Zugriff ausführen.
 * - discard() zum Aufräumen einer nicht gespeicherten Edit-Session verwenden.
 * - Bestehenden UDF-/MVI-Datenfluss auch bei komplexerer Bildlogik beibehalten.
 */
