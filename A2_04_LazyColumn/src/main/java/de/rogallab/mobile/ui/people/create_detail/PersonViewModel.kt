package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
   private val _repository: IPersonRepository
) : ViewModel() {

   // Nur das ViewModel ändert den UiState.
   private val _stateFlow: MutableStateFlow<PersonUiState> = MutableStateFlow(PersonUiState())
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   // onIntent ist der einzige öffentliche Einstieg.
   fun onIntent(intent: PersonIntent) {
      Alog.d(TAG, "intent: $intent")
      when(intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // Die Aktionen sind privat. Der Adapter erreicht sie nur über Intents.
   private fun changeFirstName(firstName: String) {
      Alog.d(TAG, "changeFirstName: ${firstName}")
      _stateFlow.update { state: PersonUiState ->
         state.copy(form = state.form.copy(firstName = firstName))
      }
   }
   private fun changeLastName(lastName: String) {
      Alog.d(TAG, "changeLastName: $lastName")
      _stateFlow.update { state: PersonUiState ->
         state.copy(form = state.form.copy(lastName = lastName))
      }
   }

   // Save übernimmt die getrimmten Namen ins Formular und legt die Person
   // über das Repository an. Das Ergebnis steht nur im Log.
   private fun save() {
      val person = _stateFlow.value.form.normalized().toPerson()
      Alog.d(TAG, "save: $person")
      _stateFlow.update { state ->
         state.copy(form = PersonForm(firstName = person.firstName, lastName = person.lastName))
      }
      viewModelScope.launch {
         _repository.create(person)  // return Result<Unit>
            .onSuccess { Alog.d(TAG, "success (save: $person)")       }
            .onFailure { failure -> Alog.d(TAG, "failure ${failure.message}") }
      }
   }

   private fun cancel() {
      Alog.d(TAG, "cancel()")
      _stateFlow.update { state -> state.copy(form = PersonForm()) }
   }

   companion object {
      const val TAG: String = "<-PersonViewModel"
   }

}

/*
 * Didaktik
 * Bei MVI kennt die UI nur eine Funktion des ViewModels: onIntent. Jede Aktion
 * ist ein Objekt vom Typ PersonIntent. when ordnet jedem Intent seine Aktion
 * zu.
 *
 * PersonIntent ist ein sealed interface. Der Compiler kennt damit alle
 * möglichen Intents. Fehlt im when ein Fall, meldet er einen Fehler.
 *
 * Lernziele
 * - Sie können Benutzeraktionen als Intents modellieren.
 * - Sie können MVI und MVVM am Aufruf des ViewModels unterscheiden.
 */
