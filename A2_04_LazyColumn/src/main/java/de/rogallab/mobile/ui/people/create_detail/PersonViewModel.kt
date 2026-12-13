package de.rogallab.mobile.ui.people.create_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Neue PersonViewModel-Version mit der Inline-Funktion updateState
class PersonViewModel(
   val personId: String?,
   private val _repository: IPersonRepository
): ViewModel() {

   // personId bestimmt, ob diese Instanz eine Person anlegt oder bearbeitet.
   private val _personId = personId?.takeUnless(String::isBlank)
   // isNew = true kennzeichnet das Anlegen einer Person.
   private val _isNew = _personId == null

   // Der initiale State hängt davon ab, ob eine Person angelegt oder bearbeitet wird.
   private val _initialState =
      if (_isNew) PersonUiState(person = Person(), isNew = true)
      else PersonUiState(isNew = false, isLoading = true)

   // StateFlow PersonScreen
   private val _stateFlow: MutableStateFlow<PersonUiState> = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<PersonUiState> = _stateFlow.asStateFlow()

   // Für den Detail-Screen einer vorhandenen Person
   // die Personendaten bei der ViewModel-Initialisierung laden.
   init {
      // Detail-Screen einer vorhandenen Person: Personendaten laden.
      if(!_isNew) loadPerson(_personId!!)
   }

   private fun loadPerson(id: String) {
      viewModelScope.launch {
         _repository.findById(id)
            // Result<Person?> wird zurückgegeben
            .onSuccess { person ->
               // person kann null sein, wenn keine Person gefunden wurde
               if (person == null) {
                  Alog.e(TAG, "Person not found: $id", )
                  return@onSuccess
               }
               // State mit der geladenen Person aktualisieren.
               _stateFlow.update { state: PersonUiState ->
                  state.copy(person = person)
               }
               Alog.d(TAG, "load(): ${stateFlow.value.person}")
            }
            .onFailure {
               Alog.e(TAG, it.message ?: "Error in load")
            }
      }
   }

   // Dispatcher: Intent in eine Action überführen.
   fun onIntent(intent: PersonIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         is PersonIntent.FirstNameChange -> changeFirstName(intent.firstName)
         is PersonIntent.LastNameChange -> changeLastName(intent.lastName)

         PersonIntent.Save -> save()
         PersonIntent.Cancel -> cancel()
      }
   }

   private fun changeFirstName(firstName: String) =
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(firstName = firstName))
      }

   private fun changeLastName(lastName: String) =
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(lastName = lastName))
      }

   private fun save() {
      // Den normalisierten Stand vor dem Repository-Schreibzugriff veröffentlichen.
      val current = _stateFlow.value.person
      val person = current.copy(
         firstName = current.firstName.trim(),
         lastName = current.lastName.trim(),
      )
      _stateFlow.update { state -> state.copy(person = person) }

      viewModelScope.launch {
         val result =
            if (_isNew) _repository.create(person)
            else _repository.update(person)

         result
            .onSuccess {
               Alog.d(TAG, "save success: ${stateFlow.value.person}")
            }
            .onFailure {
               Alog.e(TAG, it.message ?: "Error in save")
            }
      }
   }

   fun cancel() {
      Alog.d(TAG, "cancel()")
      _stateFlow.update { state: PersonUiState ->
         state.copy(person = state.person.copy(firstName = "", lastName = ""))
      }
   }

   companion object {
      private const val TAG = "<-PersonViewModel"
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