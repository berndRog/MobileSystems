package de.rogallab.mobile.ui.people.create_detail.mvi

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.PersonForm
import de.rogallab.mobile.ui.people.create_detail.PersonUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PersonViewModelMvi(
   // repository: IPersonRepository
) : ViewModel() {

   // StateFlow
   private val _stateFlow: MutableStateFlow<PersonUiState> = MutableStateFlow(PersonUiState())
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   // Processing intents
   fun onIntent(intent: PersonIntent) {
      Alog.d(TAG, "intent: $intent")
      when(intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)
         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   // Actions are private!!!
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

   private fun save() {
      val person = _stateFlow.value.form.toPerson()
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
 * Didaktik und Lernziele
 *
 * - Namenseingaben bleiben während des Tippens als Rohwerte im UiState.
 *   Der Zwischenstand "Anna " ist zum Eingeben von "Anna Lena" erforderlich.
 * - Erst Save entfernt äußere Leerzeichen und aktualisiert den UiState.
 *   Innere Leerzeichen bleiben erhalten. Die einfache Architektur bleibt bestehen.
 */
