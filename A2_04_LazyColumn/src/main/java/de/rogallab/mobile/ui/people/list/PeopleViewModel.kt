package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ViewModel der Liste (MVI)
class PeopleViewModel(
   private val _repository: IPersonRepository,
) : ViewModel() {

   // nur das ViewModel ändert den UiState
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()

   private var _observation: Job? = null // laufende Beobachtung

   // Beobachtung startet mit dem ViewModel
   init {
      observePeople()
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "onIntent: $intent")
      when (intent) {
         // ohne Navigation: Create/Update noch wirkungslos
         PeopleIntent.Create, is PeopleIntent.Update -> Unit
         is PeopleIntent.Remove -> remove(intent.personId)
      }
   }

   // Room sendet nach jedem Write neue Liste; UiState folgt
   private fun observePeople() {

      // neue Beobachtung beendet die alte
      _observation?.cancel()

      // Ladeanzeige bis zur ersten Liste
      _stateFlow.update { it.copy(isLoading = true) }
      _observation = viewModelScope.launch {
         _repository.observeAll().collect { result ->

            result
               // Erfolg: neue Liste ersetzt die alte
               .onSuccess { people ->
                  _stateFlow.update { it.copy(people = people, isLoading = false) }
                  Alog.d("<-PeopleViewModel", "observePeople ${_stateFlow.value.people.size}")
               }

               // Fehler: Flow endet, Ladeanzeige weg, Fehler nur im Log
               .onFailure {
                  _stateFlow.update { it.copy(isLoading = false) }
                  Alog.e("<-PeopleViewModel", "observePeople failed")
               }
         }
      }
   }

   // Room sendet nach dem Write neue Liste: remove ändert den UiState nicht
   private fun remove(id: String) {
      findPerson(id) ?: return
      viewModelScope.launch {
         _repository.remove(id)
            .onSuccess {  }
            .onFailure {
               Alog.e("<-PeopleViewModel", it.message ?: "Error in remove")
            }
      }
   }

   // Liste kann sich seit dem Klick geändert haben
   private fun findPerson(id: String): Person? {
      val item = _stateFlow.value.people.find { it.id == id }
      if (item == null) Alog.e("<-PeopleViewModel", "Person not found")
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * Repository. Nach jedem Write sendet Room eine neue Liste.
 *
 * Beim Löschen ruft das ViewModel nur das Repository auf. Danach ändert sich
 * der UiState über den Flow. Scheitert das Löschen, bleibt die Liste
 * unverändert.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können erklären, warum die Liste nach dem Löschen von selbst stimmt.
 */
