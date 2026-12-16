package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.ui.people.PersonValidator
import de.rogallab.mobile.ui.people.normalized
import de.rogallab.mobile.ui.people.toNullableInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
   personId: String?,
   private val repository: IPersonRepository,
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

   // Ohne id legt der Editor eine neue Person an (Create). Mit id ändert er
   // eine vorhandene Person (Update).
   private val state = MutableStateFlow(
      PersonUiState(
         person = if (id == null) Person() else Person(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen. Der Guard
   // sperrt in dieser Zeit weitere Intents.
   private var isFinished = false

   init {
      // Nur beim Update lädt der Editor zuerst die Person aus Room.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI. Jeder erlaubte
   // Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updatePerson { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updatePerson { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updatePerson { it.copy(email = intent.email.toNullableInput()) }
         is PersonIntent.PhoneChange -> updatePerson { it.copy(phone = intent.phone.toNullableInput()) }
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
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Person in das Formular. Auch Retry
   // verwendet diese Funktion.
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
               state.update { it.copy(person = person, mode = EditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-PersonViewModel", "Failed to load person", it)
            failLoad(PersonLoadFailure.Failed(strings.getString(R.string.error_person_load)))
         }
      }
   }

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val person = current.person.normalized()
      updatePerson { person }
      validator.validatePerson(person)?.let { error ->
         effectsOut.launchShowError(error)
         return
      }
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

   private fun updatePerson(change: (Person) -> Person) {
      state.update { it.copy(person = change(it.person)) }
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
 * Das ViewModel ist die Mitte des MVI-Musters. Der Adapter sendet einen Intent.
 * allows prüft an einer Stelle, ob der EditorMode ihn erlaubt. Danach ändert
 * das ViewModel den UiState, und Compose zeichnet den Screen neu.
 *
 * Der UiState beschreibt, was dauerhaft sichtbar ist. Dazu gehören die Person,
 * der Modus und ein Ladefehler.
 *
 * Fehlermeldungen und Anweisungen zur Navigation gelten nur einmal. Das
 * ViewModel sendet sie als Effects an den Adapter zurück. ShowError zeigt eine
 * Fehlermeldung. Saved und Cancelled führen zurück zur Liste. Nach Saved
 * erscheint dort die Erfolgsmeldung.
 *
 * Das Repository liefert ein Result. onSuccess und onFailure behandeln beide
 * Fälle direkt am Aufruf. Cancellation ist kein Fehler. Sie beendet die
 * Coroutine und erreicht keinen der beiden Zweige.
 *
 * Save läuft in einer festen Reihenfolge: aufbereiten, prüfen, sperren,
 * schreiben. Nur ein Erfolg schließt den Editor. Nach einem Fehler bleiben die
 * Eingaben erhalten.
 *
 * Lernziele
 * - Sie können Intents, UiState, Effects und Result in einem ViewModel
 *   verbinden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 */
