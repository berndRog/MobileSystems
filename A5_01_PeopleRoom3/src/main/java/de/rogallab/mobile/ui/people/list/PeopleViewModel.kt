package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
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
   private val _readModel: IPersonReadModel,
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
         // Zwei Schritte: RequestRemove fragt nach, ConfirmRemove löscht.
         // Ein Wischen passiert leicht aus Versehen.
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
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
         // Die Liste liest über das ReadModel. Es liefert fertige Einträge
         // für die Liste. Das Repository bleibt für Writes zuständig.
         _readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false) }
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

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      _effects.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = _strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = _strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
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

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      // Hier läuft noch keine Coroutine. launchShowError startet eine.
      if (item == null) _effects.launchShowError(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * ReadModel. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Eine Wischgeste kommt hier als Intent an. Update öffnet die Person.
 * RequestRemove fragt über einen Effect nach. Erst ConfirmRemove löscht.
 * Dazwischen entscheidet der Nutzer in der Snackbar.
 *
 * confirmRemove entfernt die Person nicht selbst aus dem UiState. Es löscht nur
 * die Zeile in Room. Room bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lesen und Schreiben sind getrennt. Die Liste liest PersonListItem aus dem
 * ReadModel. Löschen läuft weiter über das Repository.
 *
 * Lernziele
 * - Sie können eine Geste als Intent verarbeiten.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 * - Sie können einen Flow aus einem ReadModel mit einem UiState verbinden.
 */
