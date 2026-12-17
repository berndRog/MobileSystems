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
import de.rogallab.mobile.shared.ui.removal.VisualRemovalDelegate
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
   private val visualRemoval = VisualRemovalDelegate(Person::id)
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
         is PeopleIntent.Remove -> removeVisually(intent.personId)
         is PeopleIntent.UndoRemove -> {
            if (visualRemoval.undo(intent.personId)) publishVisiblePeople(intent.personId)
         }
         is PeopleIntent.CommitRemove -> commitRemove(intent.personId)
         PeopleIntent.RestoreHandled -> state.update { it.copy(restoredPersonId = null) }
      }
   }

   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         repository.observeAll().collect { result ->
            result.onSuccess { items ->
               visualRemoval.update(items)
               state.update { it.copy(people = visualRemoval.visibleItems(), isLoading = false) }
            }.onFailure {
               Alog.e("<-PeopleViewModel", "Failed to observe people", it)
               val message = strings.getString(R.string.error_people_observe)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun removeVisually(id: String) {
      val person = findPerson(id) ?: return
      if (!visualRemoval.remove(person)) return
      publishVisiblePeople()
      effectsOut.launchEmit(
         PeopleEffect.ShowUndo(
            message = strings.getString(R.string.message_person_removed, person.fullName),
            actionLabel = strings.getString(R.string.action_undo),
            personId = id,
         ),
      )
   }

   private fun commitRemove(id: String) {
      if (visualRemoval.pending(id) == null) return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { visualRemoval.commit(id) }
            .onFailure {
               visualRemoval.restore(id)
               publishVisiblePeople(id)
               effectsOut.showError(R.string.error_person_remove, it)
            }
      }
   }

   private fun publishVisiblePeople(restoredId: String? = null) {
      state.update {
         it.copy(people = visualRemoval.visibleItems(), restoredPersonId = restoredId)
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): Person? {
      val item = state.value.people.find { it.id == id }
      if (item == null) effectsOut.launchShowError(R.string.error_person_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste ist reaktiv. Das ViewModel beobachtet einen Flow aus dem
 * Repository. Nach jedem Write sendet Room eine neue Liste. Das gilt auch für
 * Änderungen aus dem Editor.
 *
 * Eine Wischgeste kommt hier als Intent an. Detail öffnet die Person.
 * Remove blendet die Person aus. Die Snackbar bietet Undo an. Undo blendet
 * sie ohne Write wieder ein. Erst CommitRemove löscht sie im Repository.
 * Bei einem Fehler blendet das ViewModel die Person wieder ein.
 *
 * Ein Lesefehler beendet den Flow. Der Fehler bleibt im UiState sichtbar. Retry
 * startet eine neue Beobachtung.
 *
 * Lernziele
 * - Sie können eine Geste als Intent verarbeiten.
 * - Sie können verzögertes Löschen mit Undo umsetzen.
 * - Sie können einen Flow aus Room mit einem UiState verbinden.
 */
