package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _repository: IPersonRepository,
   private val _strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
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
   private var _readJob: Job? = null

   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Der Adapter sendet Read, sobald die Liste aktiv wird. Ein
         // init-Block würde nur beim ersten Öffnen laden.
         PeopleIntent.Read -> readPeople()
         // Ein Doppelklick auf Retry startet keinen zweiten Abruf.
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null && !_stateFlow.value.isLoading) readPeople()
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

   private fun readPeople() {
      // Ein neuer Abruf ersetzt den laufenden. Der abgebrochene Abruf
      // ändert den UiState nicht mehr.
      _readJob?.cancel()
      // loadFailure bleibt stehen, bis ein Abruf gelingt.
      _stateFlow.update { it.copy(isLoading = true) }
      _readJob = viewModelScope.launch {
         _readModel.selectListItems().onSuccess { items ->
            _stateFlow.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
         }.onFailure { throwable ->
            // Das Log zeigt den technischen Grund. Der Nutzer sieht die
            // Meldung im Screen.
            Alog.e("<-PeopleViewModel", "Failed to read people", throwable)
            val fallback = _strings.getString(R.string.error_people_observe)
            val message = throwable.userMessageOr(fallback, _strings)
            // Die bisherige Liste bleibt im UiState.
            _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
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
      viewModelScope.launch {
         _repository.remove(id)
            .onSuccess {
               // Nach dem DELETE lädt die Liste neu. Scheitert nur das
               // Neuladen, ist das ein Ladefehler und kein Löschfehler.
               readPeople()
               _effects.showMessage(R.string.message_person_removed, item.fullName)
            }
            .onFailure {
               val fallback = _strings.getString(R.string.error_person_remove)
               _effects.showError(it.userMessageOr(fallback, _strings), it)
            }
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
 * REST liefert keine Änderungen von selbst. Jeder Read ruft die Liste einmal
 * vom Server ab. Der Adapter sendet Read, sobald die Liste aktiv wird. Nach
 * einem Delete lädt das ViewModel die Liste selbst neu.
 *
 * Eine Wischgeste kommt hier als Intent an. Update öffnet die Person.
 * RequestRemove fragt über einen Effect nach. Erst ConfirmRemove löscht.
 * Dazwischen entscheidet der Nutzer in der Snackbar.
 *
 * confirmRemove entfernt die Person nicht selbst aus dem UiState. Der
 * Server bleibt damit die einzige maßgebliche Datenquelle.
 *
 * Ein Lesefehler bleibt im UiState, bis ein Abruf gelingt. Auch während
 * Retry bleibt er sichtbar. Sonst würde kurz die alte Liste aufblitzen, als
 * wäre der Server wieder erreichbar.
 *
 * Lernziele
 * - Sie können einen One-Shot Read mit einem UiState verbinden.
 * - Sie können begründen, wann die Liste neu geladen wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
