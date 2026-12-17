package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   // Der Dispatcher löst String-Ressourcen auf, schreibt Fehler ins Log und
   // sendet den Effect.
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val state = MutableStateFlow(PeopleUiState())
   val stateFlow = state.asStateFlow()
   private var observation: Job? = null

   init {
      observePeople()
   }

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         PeopleIntent.RetryLoad -> if (state.value.loadFailure != null) observePeople()
         // Ohne Navigation haben diese beiden Intents noch keine Wirkung.
         PeopleIntent.Create, is PeopleIntent.Detail -> Unit
         is PeopleIntent.Remove -> remove(intent.personId)
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         // Die Wartezeit macht das Laden sichtbar.
         delay(1000)
         repository.observeAll().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(people = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = strings.getString(R.string.error_people_observe)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun remove(id: String) {
      val item = findPerson(id) ?: return
      viewModelScope.launch {
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { effectsOut.showError(R.string.error_person_remove, it) }
      }
   }

   // Die Liste kann sich seit dem Klick geändert haben.
   private fun findPerson(id: String): Person? {
      val item = state.value.people.find { it.id == id }
      if (item == null) effectsOut.launchShowError(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * Repository. Nach jedem Write sendet Room eine neue Liste.
 *
 * Löschen zeigt beide Ausgänge des ViewModels. Room sendet eine neue Liste, und
 * der UiState ändert sich. Dazu kommt ein Effect mit der Meldung. Scheitert das
 * Löschen, bleibt die Liste unverändert, und es kommt nur die Fehlermeldung.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können Ladefehler und Aktionsfehler verschieden behandeln.
 */
