package de.rogallab.mobile.ui.people.create_detail.mvi

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.PersonForm
import de.rogallab.mobile.ui.people.create_detail.PersonUiState
import de.rogallab.mobile.ui.people.create_detail.normalized
import de.rogallab.mobile.ui.people.create_detail.toPerson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PersonViewModelMvi(
   // repository: IPersonRepository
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

   // Ein Repository gibt es hier noch nicht. Save übernimmt nur die
   // getrimmten Namen in das Formular.
   private fun save() {
      val person = _stateFlow.value.form.normalized().toPerson()
      Alog.d(TAG, "save: $person")
      _stateFlow.update { state ->
         state.copy(form = PersonForm(firstName = person.firstName, lastName = person.lastName))
      }
   }

   private fun cancel() {
      Alog.d(TAG, "cancel()")
      _stateFlow.update { state -> state.copy(form = PersonForm()) }
   }

   companion object {
      const val TAG: String = "<-PersonViewModelMvi"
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
