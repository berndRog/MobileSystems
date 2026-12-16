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
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {
   private val id = personId?.toNullableInput()
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _tag = "<-PersonViewModel",
   )
   private val state = MutableStateFlow(
      PersonUiState(
         form = if (id == null) PersonForm() else PersonForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Bis zum Ende der Exit-Animation kann der Entry noch Intents senden.
   private var isFinished = false

   init {
      if (id != null) load(id)
   }

   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         is PersonIntent.GalleryImageSelected -> importImage(intent.sourceUri)
         is PersonIntent.CameraImageTaken ->
            updateForm { it.copy(imagePath = intent.imagePath) }
         is PersonIntent.ImageFailed -> showError(intent.message)
         PersonIntent.RemoveImage -> updateForm { it.copy(imagePath = null) }
         PersonIntent.RetryLoad -> load(checkNotNull(id))
         PersonIntent.Save -> save(current)
         PersonIntent.Cancel -> {
            isFinished = true
            effectsOut.launchEmit(PersonEffect.Cancelled)
         }
      }
   }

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

   private fun load(id: String) {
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

   private fun importImage(uri: Uri) {
      setMode(EditorMode.ImportingImage)
      viewModelScope.launch {
         storage.copyImageToAppStorage(uri)
            .onSuccess { path -> updateForm { it.copy(imagePath = path) } }
            .onFailure {
               if (!isFinished) effectsOut.showError(SharedR.string.error_image_save, it)
            }
         setMode(EditorMode.Ready)
      }
   }

   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validatePerson(form)?.let { error ->
         showError(error)
         return
      }
      val person = form.toPerson()
      setMode(EditorMode.Saving)
      viewModelScope.launch {
         delay(timing.delayWrite)
         val result = if (current.isNew) repository.create(person)
            else repository.update(person)
         result.onSuccess {
            isFinished = true
            effectsOut.emit(PersonEffect.Saved(person.fullName))
         }.onFailure {
            setMode(EditorMode.Ready)
            effectsOut.showError(R.string.error_person_save, it)
         }
      }
   }

   private fun showError(message: String) {
      viewModelScope.launch {
         if (!isFinished) effectsOut.showError(message)
      }
   }

   private fun updateForm(change: (PersonForm) -> PersonForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: PersonLoadFailure) {
      // Der Modus und der zugehörige Fehler erscheinen im selben UiState.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
   }
}

/*
 * Didaktik
 * Der Editor hält den Bildpfad im Formular. Save schreibt einen Snapshot.
 * Cancel beendet den Visit. Room und die vorhandenen Dateien bleiben gleich.
 *
 * Lernziele
 * - Sie können Intents mit einem UiState und einem Result verarbeiten.
 * - Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.
 */
