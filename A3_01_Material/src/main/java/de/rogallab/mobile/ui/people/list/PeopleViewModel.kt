package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.PersonUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Neue PersonViewModel-Version mit der Inline-Funktion updateState
class PeopleViewModel(
   private val _stringProvider: IStringProvider,
   private val _repository: IPersonRepository
): ViewModel() {

   // StateFlow PeopleUiState
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()

   // Job zur Beobachtung von Änderungen an der Personenliste im Repository
   private var _observeJob: Job? = null

   // Die reaktive Beobachtung starten
   init {
      Alog.i(TAG, "init: observePeople()")
      observePeople()
   }

   // Repository-Änderungen beobachten und den UI-State entsprechend aktualisieren.
   private fun observePeople() {
      _observeJob?.cancel()

      _observeJob = viewModelScope.launch {
         // Den Ladeindikator bis zum ersten Ergebnis anzeigen.
         _stateFlow.update { state: PeopleUiState -> state.copy(isLoading = true) }
         delay(1000) // Ladeverzögerung simulieren


         // Änderungen an der Personenliste im Repository beobachten.
         _repository.observeAll().collect { result: Result<List<Person>> ->

            result
               // Bei erfolgreicher Repository-Operation den UI-State mit der Personenliste aktualisieren.
               .onSuccess { people ->
                  _stateFlow.update { state: PeopleUiState ->
                     state.copy(people = people)
                  }
                  Alog.d(TAG, "observePeople: people=${_stateFlow.value.people.size}")
               }

               // Bei fehlgeschlagener Repository-Operation eine Fehlermeldung anzeigen.
               .onFailure { throwable ->
                  val error = _stringProvider.getString(R.string.error_people_observe)
                  Alog.e(TAG, error, throwable)
               }

            // Das Loading-Flag unabhängig von Erfolg oder Fehler zurücksetzen.
            _stateFlow.update { state: PeopleUiState ->
               state.copy(isLoading = false)
            }
         }
      }
   }

   // Dispatcher: Intent in eine Action überführen.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         PeopleIntent.Create -> Unit    // Navigation zum Anlegen wird in der UI-Schicht behandelt.
         is PeopleIntent.Detail -> Unit // Navigation zu Details wird in der UI-Schicht behandelt.
         is PeopleIntent.Remove -> remove(intent.person)
      }
   }

   private fun remove(person: Person) {
      viewModelScope.launch {
         _repository.remove(person)
            .onSuccess {
               val message = _stringProvider.getString(
                  R.string.message_person_removed, person.fullName)
               Alog.d(TAG, "remove success: $message")
            }
            .onFailure {
               Alog.e(TAG, it.message ?: "Error in remove")
            }
      }
   }

   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}
