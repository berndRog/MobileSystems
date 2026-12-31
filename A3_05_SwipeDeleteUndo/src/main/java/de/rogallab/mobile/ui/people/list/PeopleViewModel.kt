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
   private val _repository: IPersonRepository,   // Liste beobachten, Person löschen (Room)
   private val _strings: IStringProvider,        // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<PeopleEffect>, // Effects; by reicht sie ohne eigenen Code weiter
   private val _timing: AppTiming,               // Pausen für Laden/Löschen (Tests: 0)
) : ViewModel(), IEffectSource<PeopleEffect> by effectDelegate {
   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = "<-PeopleViewModel",
   )

   // merkt sich ausgeblendete Personen; löscht nichts
   private val _visualRemoval = VisualRemovalDelegate(Person::id)

   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()
   private var _observation: Job? = null // Retry beendet damit die alte Beobachtung

   init {
      observePeople() // beobachtet Room: Änderungen kommen ohne neuen Abruf
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: PeopleIntent) {
      Alog.d("<-PeopleViewModel", "intent: $intent")
      when (intent) {
         // Retry nur nach einem Fehler
         PeopleIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observePeople()
         // ViewModel navigiert nicht: meldet das Ziel (null = neue Person)
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Update -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.Remove -> removeVisually(intent.personId)
         // Undo: nur Anzeige zurück, in Room ist noch nichts gelöscht
         is PeopleIntent.UndoRemove -> {
            closeUndo(intent.personId)
            if (_visualRemoval.undo(intent.personId)) publishVisiblePeople(intent.personId)
         }
         is PeopleIntent.CommitRemove -> commitRemove(intent.personId)
         // Screen hat gescrollt: zurücksetzen, sonst bei jeder Liste erneut
         PeopleIntent.RestoreHandled -> _stateFlow.update { it.copy(restoredPersonId = null) }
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
                  _visualRemoval.update(items) // auch neue Listen ohne ausgeblendete Personen
                  _stateFlow.update { it.copy(people = _visualRemoval.visibleItems(), isLoading = false) }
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

   private fun removeVisually(id: String) {
      val person = findPerson(id) ?: return
      if (!_visualRemoval.remove(person)) return // zweites Wischen: ohne Wirkung
      publishVisiblePeople()
      val undo = PeopleEffect.ShowUndo(
         message = _strings.getString(R.string.message_person_removed, person.fullName),
         actionLabel = _strings.getString(R.string.action_undo),
         personId = id,
      )
      // offene Undos im UiState: nach Drehung zeigt AppNavigation sie erneut
      _stateFlow.update { it.copy(openUndos = it.openUndos + undo) }
      _effects.launchEmit(undo)
   }

   private fun closeUndo(id: String) {
      _stateFlow.update { current ->
         current.copy(openUndos = current.openUndos.filterNot { it.personId == id })
      }
   }

   private fun commitRemove(id: String) {
      if (_visualRemoval.pending(id) == null) return // nach Undo: nichts zu löschen
      closeUndo(id)                                  // Löschen läuft: nach Drehung kein Undo mehr
      // Zeile ist ausgeblendet; Room sendet danach die Liste ohne Person
      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause steht für langsamen Write (Tests: AppTiming = 0)
         _repository.remove(id)
            .onSuccess { _visualRemoval.commit(id) }
            // Write gescheitert: Person erscheint wieder, Liste scrollt zu ihr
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

   // Liste kann sich seit dem Klick geändert haben
   private fun findPerson(id: String): Person? {
      val item = _stateFlow.value.people.find { it.id == id }
      // noch keine Coroutine: launchShowError startet eine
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
