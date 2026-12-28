package de.rogallab.mobile.ui.people.create_detail.mvvm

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

// MVVM-Variante. Adapter ruft Funktionen direkt auf.

class PersonViewModelMvvm(
   // repository: IPersonRepository
) : ViewModel() {

   // Nur das ViewModel ändert den UiState.
   private val _stateFlow: MutableStateFlow<PersonUiState> = MutableStateFlow(PersonUiState())
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   // Für jedes Ereignis gibt es eine öffentliche Funktion.
   fun changeFirstName(firstName: String) {
      Alog.d(TAG, "changeFirstName: $firstName")
      _stateFlow.update { state: PersonUiState ->

         state.copy(form = state.form.copy(firstName = firstName))
      }
   }

   fun changeLastName(lastName: String) {
      Alog.d(TAG, "changeLastName: $lastName")
      _stateFlow.update { state: PersonUiState ->
         state.copy(form = state.form.copy(lastName = lastName))
      }
   }

   // Save übernimmt nur die getrimmten Namen in das Formular.
   // Ein Repository gibt es hier noch nicht.
   fun save() {
      val person = _stateFlow.value.form.normalized().toPerson()
      Alog.d(TAG, "save: $person")
      _stateFlow.update { state ->
         state.copy(form = PersonForm(firstName = person.firstName, lastName = person.lastName))
      }
   }

   fun cancel() {
      Alog.d(TAG, "cancel()")
      _stateFlow.update { state -> state.copy(form = PersonForm()) }
   }

   companion object {
      const val TAG: String = "<-PersonViewModelMvvm"
   }

}

/*
 * Didaktik
 * Das ViewModel hält das Formular außerhalb von Compose. Es übersteht eine
 * Drehung des Geräts. Die Eingaben bleiben deshalb erhalten.
 *
 * Bei MVVM ruft die UI für jedes Ereignis eine eigene Funktion auf. Das ist
 * einfach zu lesen. Mit jeder neuen Aktion wächst aber die öffentliche
 * Schnittstelle des ViewModels.
 *
 * Lernziele
 * - Sie können ein Formular mit StateFlow im ViewModel halten.
 * - Sie können erklären, warum die Eingaben eine Drehung überstehen.
 */
