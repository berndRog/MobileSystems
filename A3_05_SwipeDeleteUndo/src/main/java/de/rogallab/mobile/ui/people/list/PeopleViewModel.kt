package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IVisualRemoval
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _visualRemoval: IVisualRemoval<Person>,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Den injizierten Transport für Meldungen und fachliche Effects wiederverwenden.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // StateFlow PeopleUiState
   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow = _stateFlow.asStateFlow()

   // Job zur Beobachtung von Repository-Änderungen
   private var _observeJob: Job? = null

   // Die reaktive Beobachtung starten
   init {
      Alog.i(TAG, "init: observePeople()")
      observePeople()
   }

   // Repository beobachten und Listen-State aktualisieren.
   private fun observePeople() {
      // Vor einem neuen Beobachtungs-Job den vorhandenen Job abbrechen.
      _observeJob?.cancel()

      // Den Ladeversuch vor dem Start markieren, damit Retry-Aufrufe nicht überlappen.
      _stateFlow.update { state ->
         state.copy(isLoading = true, loadFailure = null)
      }

      _observeJob = viewModelScope.launch {


         // Erfolgreiche Room-Emissionen halten die Liste aktuell.
         // Result.failure beendet diesen Collector. Erst RetryLoad startet eine neue Beobachtung.
         delay(_timing.delayRead)

         _repository.observeAll().collect { result ->
            result
               // Bei erfolgreicher Repository-Operation den UI-State mit der Personenliste aktualisieren.
               .onSuccess { people ->
                  currentCoroutineContext().ensureActive()
                  _visualRemoval.update(people)

                  _stateFlow.update { state ->
                     state.copy(people = _visualRemoval.visibleItems(),
                        isLoading = false, loadFailure = null)
                  }
               }

               // Bei fehlgeschlagener Repository-Operation eine Fehlermeldung im UI-State setzen.
               .onFailure { throwable ->
                  if (throwable is CancellationException) throw throwable
                  currentCoroutineContext().ensureActive()
                  val error = _stringProvider.getString(R.string.error_people_observe)
                  Alog.e(TAG, error, throwable)
                  _stateFlow.update { state ->
                     state.copy(isLoading = false, loadFailure = error)
                  }
               }
         }
      }
   }

   // Eingehende UI-Intents an die zugehörige Action weiterleiten.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.Remove -> removeVisually(intent.person)
         is PeopleIntent.UndoRemove -> undoRemove(intent.personId)
         PeopleIntent.RestoreHandled -> restoreHandled()
         is PeopleIntent.CommitRemove -> commitRemove(intent.personId)
         PeopleIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observePeople()
            }
      }
   }

   // Das Element ausblenden, bis die Snackbar Undo oder endgültiges Löschen entschieden hat.
   private fun removeVisually(person: Person) {
      if (!_visualRemoval.remove(person)) return
      publishVisiblePeople(restoredPersonId = null)

      viewModelScope.launch {
         _effects.emit(PeopleEffect.ShowUndo(
            message = _stringProvider.getString(R.string.message_person_removed, person.fullName),
            actionLabel = _stringProvider.getString(R.string.action_undo),
            personId = person.id,
         ))
      }
   }

   private fun undoRemove(personId: String) {
      if (!_visualRemoval.undo(personId)) return
      publishVisiblePeople(restoredPersonId = personId)
   }

   private fun restoreHandled() {
      if (_stateFlow.value.restoredPersonId == null) return
      _stateFlow.update { state -> state.copy(restoredPersonId = null) }
   }

   // Nur persistieren, wenn die Undo-Snackbar ohne ihre Action geschlossen wurde.
   private fun commitRemove(personId: String) {
      val person = _visualRemoval.pending(personId) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)

         _repository.remove(person)
            .onSuccess {
               _visualRemoval.commit(personId)
            }
            .onFailure { throwable ->
               _visualRemoval.restore(personId)
               publishVisiblePeople(restoredPersonId = personId)
               _effects.showError(R.string.error_person_remove, throwable)
            }
      }
   }

   private fun publishVisiblePeople(restoredPersonId: String? = _stateFlow.value.restoredPersonId) {
      _stateFlow.update { state ->
         state.copy(
            people = _visualRemoval.visibleItems(),
            restoredPersonId = restoredPersonId,
         )
      }
   }

   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - PeopleUiState beschreibt den dauerhaften Zustand der Personenliste.
 *   Änderungen verwenden konsequent state: PeopleUiState als Lambda-Parameter.
 *
 * - Ein Listen-Ladefehler bleibt im State sichtbar. Erst RetryLoad startet
 *   einen neuen Collector; erfolgreiche Room-Emissionen aktualisieren die Liste.
 * - Fehler einzelner Benutzeraktionen bleiben einmalige ShowError-Effects.
 *
 * - Create und Detail erzeugen NavigateTo für den Navigation-3-Backstack.
 * - IVisualRemoval verwaltet die vorübergehend ausgeblendeten Personen.
 *   Undo macht sie ohne Repository-Aufruf wieder sichtbar; CommitRemove
 *   persistiert die Löschung nach Ablauf der Snackbar. Ein Fehler stellt
 *   die Person wieder her und wird als ShowError ausgegeben.
 *
 * - EffectDispatcher übernimmt Aktionsmeldungen und deren Fehlerlogging wie
 *   in A3_02. Ladefehler bleiben lokal aufgelöster UiState.
 *   Die Effects transportieren weiterhin fertige Strings.
 *
 * - launchEmit startet die Navigation aus der Intent-Verarbeitung. Innerhalb
 *   laufender Operationen werden Effects suspendierend und ohne zusätzliche
 *   Versand-Coroutine gesendet. Der Delegate und die UI-Consumer bleiben gleich.
 *
 * Lernziele:
 *
 * - Gemeinsame Effect-Infrastruktur in mehreren ViewModels einsetzen.
 * - Dauerhafte Ladefehler von einmaligen Aktionsfehlern unterscheiden.
 * - Navigation als einmaligen Effect an den Backstack weitergeben.
 * - Fachliche Bestätigungs-/Undo-Effects von allgemeinen Meldungen unterscheiden.
 * - Bestehende Coroutine-Lebensdauern beim vereinheitlichten Versand erhalten.
 */
