package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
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
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate {

   private val id = personId?.toNullableInput()

   // Der Dispatcher löst String-Ressourcen auf, schreibt Fehler ins Log und
   // sendet den Effect.
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PersonEffect.ShowError(it) },
      _messageEffect = { PersonEffect.ShowMessage(it) },
      _tag = "<-PersonViewModel",
   )

   // Ohne id legt der Editor eine neue Person an (Create). Mit id ändert er
   // eine vorhandene Person (Update).
   private val state = MutableStateFlow(
      PersonUiState(
         form = if (id == null) PersonForm() else PersonForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   init {
      // Nur beim Update lädt der Editor zuerst die Person aus Room.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI. Jeder erlaubte
   // Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: PersonIntent) {
      val current = state.value
      if (!allows(intent, current)) return
      when (intent) {
         is PersonIntent.FirstNameChange -> updateForm { it.copy(firstName = intent.firstName) }
         is PersonIntent.LastNameChange -> updateForm { it.copy(lastName = intent.lastName) }
         is PersonIntent.EmailChange -> updateForm { it.copy(email = intent.email) }
         is PersonIntent.PhoneChange -> updateForm { it.copy(phone = intent.phone) }
         PersonIntent.RetryLoad -> load(checkNotNull(id))
         PersonIntent.Save -> save(current)
         // Cancel verwirft die Eingaben. Eine neue Person beginnt wieder leer.
         // Eine vorhandene Person liest der Editor noch einmal aus Room.
         // Die neue ID setzt in PersonScreen über key auch die Eingabefelder
         // zurück.
         PersonIntent.Cancel -> {
            if (id == null) state.value = PersonUiState()
            else load(id)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: PersonIntent,
      current: PersonUiState,
   ): Boolean = when (intent) {
      PersonIntent.Cancel ->
         current.mode == EditorMode.Ready || current.mode == EditorMode.LoadFailed

      PersonIntent.RetryLoad ->
         current.mode == EditorMode.LoadFailed && current.loadFailure != null

      else -> current.mode == EditorMode.Ready
   }

   // load überträgt die gespeicherte Person in das Formular. Auch Retry
   // verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         // Die Wartezeit macht das Laden sichtbar.
         delay(1000)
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

   // Create legt eine neue Person an. Update ändert die vorhandene Person.
   private fun save(current: PersonUiState) {
      val form = current.form.normalized()
      updateForm { form }
      validator.validatePerson(form)?.let { error ->
         // Hier läuft noch keine Coroutine. launchShowError startet eine.
         effectsOut.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val person = form.toPerson()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         val result = if (current.isNew) repository.create(person)
         else repository.update(person)
         result
            .onSuccess {
               effectsOut.showMessage(R.string.message_person_saved, person.fullName)
               if (current.isNew) {
                  // Ein leeres Formular mit neuer ID für die nächste Person.
                  // Die neue ID setzt in PersonScreen über key auch die Eingabefelder
                  // zurück.
                  state.value = PersonUiState()
               } else {
                  setMode(EditorMode.Ready)
               }
            }
            .onFailure {
               effectsOut.showError(R.string.error_person_save, it)
               setMode(EditorMode.Ready)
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
 * Das ViewModel hat zwei Ausgänge. Der UiState beschreibt, was dauerhaft
 * sichtbar ist: Formular, Modus und Ladefehler. Ein Effect meldet, was genau
 * einmal geschieht: gespeichert oder gescheitert.
 *
 * Ein Ladefehler bleibt im UiState, bis ein neuer Versuch gelingt. Der Screen
 * zeigt ihn zusammen mit dem Button für Retry. Ein Fehler beim Speichern ist
 * ein Effect. Das Formular bleibt dabei ausgefüllt.
 *
 * Es gibt zwei Arten, einen Effect zu senden. showError und showMessage sind
 * suspendierend. Sie passen in eine laufende Coroutine. launchShowError startet
 * selbst eine Coroutine und passt in eine gewöhnliche Funktion.
 *
 * Das Repository liefert ein Result. onSuccess und onFailure behandeln beide
 * Fälle direkt am Aufruf.
 *
 * Lernziele
 * - Sie können zwischen UiState und Effect wählen.
 * - Sie können das Ergebnis eines Write als Effect melden.
 * - Sie können erlaubte Aktionen aus einem Modus ableiten.
 */
