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

   // Der Delegate merkt sich, welche Personen ausgeblendet sind. Er löscht
   // nichts.
   private val _visualRemoval = VisualRemovalDelegate(Person::id)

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
         is PeopleIntent.Remove -> removeVisually(intent.personId)
         // Undo stellt nur die Anzeige wieder her. In Room ist noch nichts
         // gelöscht.
         is PeopleIntent.UndoRemove -> {
            closeUndo(intent.personId)
            if (_visualRemoval.undo(intent.personId)) publishVisiblePeople(intent.personId)
         }
         is PeopleIntent.CommitRemove -> commitRemove(intent.personId)
         // Der Screen hat gescrollt. Ohne Rücksetzen würde er es bei jeder
         // neuen Liste wiederholen.
         PeopleIntent.RestoreHandled -> _stateFlow.update { it.copy(restoredPersonId = null) }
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
               // Auch eine neue Liste aus Room zeigt ausgeblendete Personen
               // nicht.
               _visualRemoval.update(items)
               _stateFlow.update { it.copy(people = _visualRemoval.visibleItems(), isLoading = false) }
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

   private fun removeVisually(id: String) {
      val person = findPerson(id) ?: return
      // Ein zweites Wischen für dieselbe Person bleibt ohne Wirkung.
      if (!_visualRemoval.remove(person)) return
      publishVisiblePeople()
      val undo = PeopleEffect.ShowUndo(
         message = _strings.getString(R.string.message_person_removed, person.fullName),
         actionLabel = _strings.getString(R.string.action_undo),
         personId = id,
      )
      // Der UiState merkt sich die offene Rückfrage. Nach einer Drehung zeigt
      // AppNavigation sie deshalb erneut.
      _stateFlow.update { it.copy(openUndos = it.openUndos + undo) }
      _effects.launchEmit(undo)
   }

   private fun closeUndo(id: String) {
      _stateFlow.update { current ->
         current.copy(openUndos = current.openUndos.filterNot { it.personId == id })
      }
   }

   private fun commitRemove(id: String) {
      // Nach Undo gibt es nichts mehr zu löschen.
      if (_visualRemoval.pending(id) == null) return
      // Ab hier läuft das Löschen. Eine Drehung darf kein Undo mehr anbieten.
      closeUndo(id)
      // Die Zeile ist schon ausgeblendet. Nach dem Write sendet Room eine
      // Liste ohne die Person. Ein Erfolg ändert den UiState deshalb nicht.
      viewModelScope.launch {
         // Wie beim Laden: Die Pause steht für einen langsamen Write. Tests
         // setzen sie über AppTiming auf 0.
         delay(_timing.delayWrite)
         _repository.remove(id)
            .onSuccess { _visualRemoval.commit(id) }
            // Der Write ist gescheitert. Die Person erscheint wieder, und
            // die Liste scrollt zu ihr.
            .onFailure {
               _visualRemoval.restore(id)
               publishVisiblePeople(id)
               _effects.showError(R.string.error_person_remove, it)
            }
      }
   }

   private fun publishVisiblePeople(restoredId: String? = null) {
      _stateFlow.update {
         it.copy(people = _visualRemoval.visibleItems(), restoredPersonId = restoredId)
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findPerson(id: String): Person? {
      val item = _stateFlow.value.people.find { it.id == id }
      // Hier läuft noch keine Coroutine. launchShowError startet eine.
      if (item == null) _effects.launchShowError(R.string.error_person_not_found)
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
