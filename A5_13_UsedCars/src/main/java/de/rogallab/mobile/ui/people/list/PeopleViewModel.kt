package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.Globals
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeopleViewModel(
   private val _repository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Reuse the existing scope and transport; suspend calls preserve effect order.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // Holds the observable UI state of the people screen.
   private val _stateFlow: MutableStateFlow<PeopleUiState> =
      MutableStateFlow(PeopleUiState())
   // Exposes the state as a read-only StateFlow to the UI.
   val stateFlow: StateFlow<PeopleUiState> =
      _stateFlow.asStateFlow()

   // Job used to observe changes from the repository.
   private var _observeJob: Job? = null

   init {
      Alog.i(TAG, "init: observePeople()")
      observePeople()
   }

   // Observes the repository and publishes its current list as UI state.
   private fun observePeople() {
      _observeJob?.cancel()

      _observeJob = viewModelScope.launch {

         // Show the loading indicator until the first result arrives.
         _stateFlow.update { state: PeopleUiState ->
            state.copy(isLoading = true)
         }

         // Simulate a longer loading operation.

         delay(_timing.delayRead)

         _repository.observeAll().collect { result: Result<List<Person>> ->
            result
               .onSuccess { people ->
                  _stateFlow.update { state: PeopleUiState ->
                     state.copy(people = people, isLoading = false)
                  }
               }
               .onFailure { throwable ->
                  _stateFlow.update { state: PeopleUiState ->
                     state.copy(isLoading = false)
                  }

                  val fallback =
                     _stringProvider.getString(R.string.error_people_observe)
                  val error = throwable.userMessageOr(fallback, _stringProvider)
                  _effects.showError(error, throwable)
               }
         }
      }
   }

   // Dispatches incoming UI intents to the corresponding action.
   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")

      when (intent) {
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }


   // Requests confirmation before the repository is changed.
   private fun requestRemove(personId: String) {
      val person = _stateFlow.value.people.find { person: Person ->
         person.id == personId
      }

      if (person == null) {
         _effects.launchShowError(R.string.error_person_not_found)
         return
      }

      viewModelScope.launch {
         val message = _stringProvider.getString(
            R.string.message_person_remove_confirm,
            person.firstName,
            person.lastName,
         )
         val actionLabel = _stringProvider.getString(R.string.action_confirm)

         _effects.emit(PeopleEffect.ConfirmRemove(
               message = message,
               actionLabel = actionLabel,
               personId = person.id,
            ))
      }
   }

   // Deletes the person only after the confirmation action was selected.
   private fun confirmRemove(personId: String) {
      val person = _stateFlow.value.people.find { person: Person ->
         person.id == personId
      }

      if (person == null) {
         _effects.launchShowError(R.string.error_person_not_found)
         return
      }

      remove(person)
   }

   // Deletes the confirmed person from the repository.
   private fun remove(person: Person) {
      viewModelScope.launch {
         delay(_timing.delayWrite)

         _repository.remove(person)
            .onFailure { throwable ->
               val fallback =
                  _stringProvider.getString(R.string.error_person_remove)
               val error = throwable.userMessageOr(fallback, _stringProvider)
               _effects.showError(error, throwable)
            }
      }
   }


   companion object {
      private const val TAG = "<-PeopleViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - userMessageOr(...) aus Shared/UI löst klassifizierte Netzwerkfehler über
 *   IStringProvider auf. Technische Exception-Meldungen werden nicht angezeigt;
 *   andere Fehler behalten den fachlichen Fallback dieses Features.
 * - Das ursprüngliche Throwable bleibt für das Logging im EffectDispatcher erhalten.
 * - EffectDispatcher bereitet Meldungen auf und sendet über denselben Delegate.
 *   Persistente Fehler und fachliche Entscheidungen bleiben im ViewModel.
 * - launch-Aufrufe starten Versand aus Intents; showError, showMessage und emit
 *   bleiben im Kontext laufender Operationen und erhalten deren Reihenfolge.
 * - Result-Callbacks, try/catch/finally, Guards und technische Cleanup-Abläufe
 *   bleiben erhalten. Ein Fehler wird am Aufrufer nicht zusätzlich protokolliert.
 *
 * Lernziele:
 * - Meldungsaufbereitung von fachlicher Fehlerbehandlung unterscheiden.
 * - Coroutine-Lebensdauer und sequenziellen Versand typisierter Effects erhalten.
 *
 * - A5_13_UsedCars übernimmt den UDF-Ablauf der vorherigen Beispiele
 *   unverändert: Die UI sendet Intents, PeopleViewModel aktualisiert den State
 *   beziehungsweise erzeugt einmalige Effects.
 *
 * - Swipe-to-Delete verwendet weiterhin die einfache Bestätigung aus A4_01.
 *   RequestRemove verändert die Serverdaten noch nicht. Das ViewModel erzeugt
 *   zunächst ConfirmRemove mit Meldung, Action-Label und Person-ID.
 *
 * - Erst wenn die Action der Snackbar gewählt wurde, sendet die UI
 *   PeopleIntent.ConfirmRemove. Danach wird _repository.remove(...) ausgeführt.
 *   Wird die Snackbar verworfen oder läuft sie ab, bleibt die Person erhalten.
 *
 * - Neu ist nicht das ViewModel, sondern die Implementierung hinter
 *   IPersonRepository: PersonRepository greift über Retrofit auf den Server zu.
 *   Dadurch bleibt die UI unabhängig von der konkreten Datenquelle.
 *
 * - Die Löschung verwendet eine Bestätigung ohne Undo. Der gemeinsame
 *   Netzwerkfehlertext wird erst bei einem fehlgeschlagenen Repository-Zugriff aufgelöst.
 *
 * Lernziele:
 *
 * - Eine bestehende UI gegen eine neue Persistenzimplementierung weiterverwenden.
 * - Repository als Grenze zwischen ViewModel und Retrofit verstehen.
 * - Delete-Bestätigung und persistente Löschung klar voneinander trennen.
 */
