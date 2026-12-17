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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val readModel: IPersonReadModel,
   private val repository: IPersonRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<PeopleEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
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
         PeopleIntent.Create -> effectsOut.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> effectsOut.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = strings.getString(R.string.error_people_observe)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findPerson(id) ?: return
      effectsOut.launchEmit(
         PeopleEffect.ConfirmRemove(
            message = strings.getString(R.string.message_person_remove_confirm, item.fullName),
            actionLabel = strings.getString(R.string.action_confirm),
            personId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findPerson(id) ?: return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_person_removed, item.fullName) }
            .onFailure { effectsOut.showError(R.string.error_person_delete, it) }
      }
   }
   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): PersonListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * ReadModel. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Deshalb entfernt confirmRemove die Person nicht selbst aus dem UiState. Es
 * löscht nur die Zeile in Room. Room bleibt damit die einzige maßgebliche
 * Datenquelle.
 *
 * Löschen braucht zwei Intents. RequestRemove fragt über einen Effect nach.
 * Erst ConfirmRemove löscht. Dazwischen entscheidet der Nutzer in der
 * Snackbar.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar.
 * Retry startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 * - Sie können begründen, warum die Liste nach einem Write nicht neu geladen
 *   wird.
 * - Sie können eine Rückfrage vor dem Löschen umsetzen.
 */
