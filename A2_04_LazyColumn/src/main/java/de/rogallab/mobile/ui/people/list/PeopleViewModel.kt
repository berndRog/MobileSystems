package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// MVI-ViewModel für PeopleScreen
class PeopleViewModel(
   private val _repository: IPersonRepository
): ViewModel() {

   // StateFlow PersonScreen
   private val _stateFlow: MutableStateFlow<PeopleUiState> = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()


   // Job zur Beobachtung von Änderungen an der Personenliste im Repository
   private var _observeJob: Job? = null

   // ViewModel durch Beobachtung der Personenliste im Repository initialisieren.
   init {
      observePeople()
   }

   // Repository-Änderungen beobachten und den UI-State entsprechend aktualisieren.
   private fun observePeople() {

      // Vor einem neuen Beobachtungs-Job den vorhandenen Job abbrechen.
      _observeJob?.cancel()

      // Neuen Job zur Beobachtung von Repository-Änderungen starten.
      _observeJob = viewModelScope.launch {

         // Den Ladeindikator bis zum ersten Ergebnis anzeigen.
         _stateFlow.update { state: PeopleUiState ->
            state.copy(isLoading = true)
         }

         // Änderungen an der Personenliste im Repository beobachten.
         _repository.observeAll().collect { result: Result<List<Person>> ->

            // Das Muster .onSuccess { people -> ... } .onFailure { ... } behandelt das
            result
               // Repository-Operation erfolgreich: UI-State mit der Personenliste aktualisieren.
               .onSuccess { people ->
                  _stateFlow.update { state: PeopleUiState ->
                     state.copy(people = people, isLoading = false)
                  }
                  Alog.d(TAG, "observePeople ${_stateFlow.value.people.size}")
               }

               // Repository-Operation fehlgeschlagen: Im UI-State das Ende des Ladens markieren
               // und eine Fehlermeldung anzeigen.
               .onFailure {
                  _stateFlow.update { state: PeopleUiState ->
                     state.copy(isLoading = false)
                  }
                  Alog.e(TAG, "observePeople failed")
               }
         }
      }
   }

   // Dispatcher: Intent in eine Action überführen.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "onIntent: $intent")
      when (intent) {
         is PeopleIntent.OpenDetail ->
            Alog.d(TAG, "OpenDetail: Navigate to DetailScreen")
         is PeopleIntent.Remove ->
            remove(intent.person)
      }
   }

   private fun remove(person: Person) {
      viewModelScope.launch {
         _repository.remove(person)
            .onSuccess {  }
            .onFailure {
               Alog.e(TAG, it.message ?: "Error in remove")
            }
      }
   }



   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}