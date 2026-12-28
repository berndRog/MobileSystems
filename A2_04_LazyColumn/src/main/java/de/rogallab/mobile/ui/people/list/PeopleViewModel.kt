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

// Das ViewModel der Liste nach dem MVI-Muster.
class PeopleViewModel(
   private val _repository: IPersonRepository,
) : ViewModel() {

   // Nur das ViewModel ändert den UiState.
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()

   // Der Job der laufenden Beobachtung.
   private var _observation: Job? = null

   // Die Beobachtung beginnt, sobald das ViewModel entsteht.
   init {
      observePeople()
   }

   // Dispatcher onIntent ist der einzige öffentliche Einstieg.
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "onIntent: $intent")
      when (intent) {
         // Ohne Navigation hat Create/Update noch keine Wirkung.
         PeopleIntent.Create, is PeopleIntent.Update -> Unit
         is PeopleIntent.Remove -> remove(intent.personId)
      }
   }

   // Room sendet nach jedem Write eine neue Liste. Der UiState folgt ihr.
   private fun observePeople() {

      // Eine neue Beobachtung beendet zuerst die alte.
      _observation?.cancel()

      // Die Ladeanzeige bleibt, bis die erste Liste eintrifft.
      _stateFlow.update { it.copy(isLoading = true) }
      _observation = viewModelScope.launch {
         _repository.observeAll().collect { result ->

            result
               // Erfolg: Die neue Liste ersetzt die alte.
               .onSuccess { people ->
                  _stateFlow.update { it.copy(people = people, isLoading = false) }
                  Alog.d("<-PeopleViewModel", "observePeople ${_stateFlow.value.people.size}")
               }

               // Fehler: Der Flow endet. Die Ladeanzeige verschwindet, der
               // Fehler steht nur im Log.
               .onFailure {
                  _stateFlow.update { it.copy(isLoading = false) }
                  Alog.e("<-PeopleViewModel", "observePeople failed")
               }
         }
      }
   }

   // Nach dem Write sendet Room eine neue Liste. Deshalb ändert remove den
   // UiState nicht.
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

   // Die Liste kann sich seit dem Klick geändert haben.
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
