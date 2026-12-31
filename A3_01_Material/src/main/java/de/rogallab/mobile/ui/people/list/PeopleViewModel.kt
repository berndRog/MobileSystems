package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _repository: IPersonRepository, // Liste beobachten, Person löschen (Room)
   private val _strings: IStringProvider,      // Texte aus Ressourcen, ohne Context
   private val _timing: AppTiming,             // Pausen für Laden/Löschen (Tests: 0)
) : ViewModel() {
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()
   private var _observation: Job? = null // Retry beendet damit die alte Beobachtung

   init {
      observePeople()
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Retry nur nach einem Fehler
         // beobachtet Room: Änderungen kommen ohne neuen Abruf
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observePeople()
         PeopleIntent.Create, is PeopleIntent.Update -> Unit // noch ohne Navigation
         is PeopleIntent.Remove -> remove(intent.personId)
      }
   }

   private fun observePeople() {
      _observation?.cancel() // alte Beobachtung beenden
      // neuer Versuch: alter Fehler weg
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observation = viewModelScope.launch {
         delay(_timing.delayRead) // Pause macht isLoading sichtbar (Tests: AppTiming = 0)
         _repository.observeAll().collect { result ->
            result
               .onSuccess { items ->
                  _stateFlow.update { it.copy(people = items, isLoading = false) }
               }
               .onFailure {
                  // Log: technischer Grund
                  Alog.e("<-PeopleViewModel", "Failed to observe people", it)
                  val message = _strings.getString(R.string.error_people_observe)
                  _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
               }
         }
      }
   }

   private fun remove(id: String) {
      val item = findPerson(id) ?: return
      // kein UiState-Update: Room sendet nach dem Write die neue Liste
      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause: Liste ändert sich erst nach dem Write
         _repository.remove(id)    // ohne Snackbar: Meldung nur im Log
            .onSuccess { Alog.d("<-PeopleViewModel", _strings.getString(R.string.message_person_removed, item.fullName)) }
            .onFailure { Alog.e("<-PeopleViewModel", _strings.getString(R.string.error_person_remove), it) }
      }
   }

   // Liste kann sich seit dem Klick geändert haben
   private fun findPerson(id: String): Person? {
      val item = _stateFlow.value.people.find { it.id == id }
      if (item == null) Alog.e("<-PeopleViewModel", _strings.getString(R.string.error_person_not_found))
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
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können erklären, warum die Liste nach dem Löschen von selbst stimmt.
 */
