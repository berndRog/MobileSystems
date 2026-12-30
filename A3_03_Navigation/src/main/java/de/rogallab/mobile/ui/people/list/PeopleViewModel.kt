package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _repository: IPersonRepository,
   private val _strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   // Der Dispatcher löst String-Ressourcen auf, schreibt Fehler ins Log und
   // sendet den Effect.
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()
   // Der Job der laufenden Beobachtung. Retry braucht ihn, um sie zu beenden.
   private var _observation: Job? = null

   init {
      // Die Liste beobachtet Room vom Start an. Jede Änderung kommt so ohne
      // neuen Abruf an.
      observePeople()
   }

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Retry gilt nur nach einem Fehler. Ohne Fehler gibt es nichts zu
         // wiederholen.
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observePeople()
         // Das ViewModel navigiert nicht selbst. Es meldet das Ziel als
         // Effect. null steht für eine neue Person.
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Update -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.Remove -> remove(intent.personId)
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      _observation?.cancel()
      // Der alte Fehler verschwindet, sobald ein neuer Versuch beginnt.
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observation = viewModelScope.launch {
         // Room antwortet fast sofort. Die Pause macht isLoading sichtbar.
         // Tests setzen sie über AppTiming auf 0.
         delay(_timing.delayRead)
         _repository.observeAll().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(people = items, isLoading = false) }
            }.onFailure {
               // Die Meldung ist für den Nutzer. Den technischen Grund zeigt
               // nur das Log.
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = _strings.getString(R.string.error_people_observe)
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun remove(id: String) {
      val item = findPerson(id) ?: return
      // Nach dem Write sendet Room eine neue Liste. Deshalb ändert remove den
      // UiState nicht.
      viewModelScope.launch {
         // Die Pause zeigt: Die Liste ändert sich erst, wenn Room nach dem
         // Write eine neue Liste sendet.
         delay(_timing.delayWrite)
         _repository.remove(id)
            // Room sendet die neue Liste selbst. Der Effect meldet nur den
            // Erfolg.
            .onSuccess { _effects.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { _effects.showError(R.string.error_person_remove, it) }
      }
   }

   // Die Liste kann sich seit dem Klick geändert haben.
   private fun findPerson(id: String): Person? {
      val item = _stateFlow.value.people.find { it.id == id }
      // Hier läuft noch keine Coroutine. launchShowError startet eine.
      if (item == null) _effects.launchShowError(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * Repository. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Create und Update ändern den UiState nicht. Sie senden den Effect NavigateTo.
 * Den Wechsel zum Editor führt AppNavigation aus.
 *
 * remove entfernt die Person nicht selbst aus dem UiState. Es löscht nur die
 * Zeile in Room. Room bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können einen Klick in einen Navigation-Effect übersetzen.
 */
