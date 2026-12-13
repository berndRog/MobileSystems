package de.rogallab.mobile.ui.people.create_detail.mvvm

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// MVVM-ViewModel für PersonScreen.

class PersonViewModelMvvm(
   // repository: IPersonRepository
) : ViewModel() {

   // StateFlow
   private val _stateFlow: MutableStateFlow<PersonUiState> = MutableStateFlow(PersonUiState())
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   // Ereignisse verarbeiten
   fun changeFirstName(firstName: String) {
      Alog.d(TAG, "changeFirstName: $firstName")
      _stateFlow.update { state: PersonUiState ->

         val person = state.person
         state.copy(person = person.copy(firstName = firstName))
//       state.copy(person = state.person.copy(firstName = firstName))
      }
   }

   fun changeLastName(lastName: String) {
      Alog.d(TAG, "changeLastName: $lastName")
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(lastName = lastName))
      }
   }

   fun save() {
      // Beide Namen erst beim Speichern normalisieren und dieselben Werte an die UI übergeben.
      _stateFlow.update { state ->
         state.copy(person = state.person.copy(
            firstName = state.person.firstName.trim(),
            lastName = state.person.lastName.trim(),
         ))
      }
      Alog.d(TAG, "save: ${_stateFlow.value.person}")
   }

   fun cancel() {
      Alog.d(TAG, "cancel()")
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(firstName = "", lastName = ""))
      }
   }


   companion object {
                              //12345678901234567890
      const val TAG: String = "<-PersonViewModelMvvm"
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