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
import de.rogallab.mobile.shared.ui.undo.VisualRemovalDelegate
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

   // Der Delegate merkt sich, welche Personen ausgeblendet sind. Er löscht
   // nichts.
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
            closeUndo(intent.personId)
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
               // Auch eine neue Liste aus Room zeigt ausgeblendete Personen
               // nicht.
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
      // Ein zweites Wischen für dieselbe Person bleibt ohne Wirkung.
      if (!visualRemoval.remove(person)) return
      publishVisiblePeople()
      val undo = PeopleEffect.ShowUndo(
         message = strings.getString(R.string.message_person_removed, person.fullName),
         actionLabel = strings.getString(R.string.action_undo),
         personId = id,
      )
      state.update { it.copy(openUndos = it.openUndos + undo) }
      effectsOut.launchEmit(undo)
   }

   private fun closeUndo(id: String) {
      state.update { current ->
         current.copy(openUndos = current.openUndos.filterNot { it.personId == id })
      }
   }

   private fun commitRemove(id: String) {
      // Nach Undo gibt es nichts mehr zu löschen.
      if (visualRemoval.pending(id) == null) return
      // Ab hier läuft das Löschen. Eine Drehung darf kein Undo mehr anbieten.
      closeUndo(id)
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
 * Wischen löscht hier scheinbar sofort. Die Zeile verschwindet, und die
 * Snackbar bietet Rückgängig an. In Room steht die Person aber noch. Erst wenn
 * die Snackbar ohne Undo endet, löscht CommitRemove sie wirklich. Ab diesem
 * Moment gibt es kein Undo mehr.
 *
 * Undo ist dadurch einfach. Das ViewModel blendet die Person wieder ein. Es
 * muss nichts neu anlegen, und die ID bleibt dieselbe. Wäre die Zeile schon
 * gelöscht, müsste ein zweiter Write sie zurückholen. Auch dieser könnte
 * scheitern.
 *
 * Die sichtbare Liste entsteht aus zwei Teilen: der Liste aus Room und den
 * ausgeblendeten IDs. Den zweiten Teil verwaltet VisualRemovalDelegate aus
 * Shared. Schlägt das Löschen fehl, erscheint die Person wieder und dazu eine
 * Fehlermeldung.
 *
 * Lernziele
 * - Sie können Ausblenden und Löschen voneinander trennen.
 * - Sie können begründen, warum Undo hier keinen Write braucht.
 * - Sie können nach einem Fehler den sichtbaren Zustand wiederherstellen.
 */
