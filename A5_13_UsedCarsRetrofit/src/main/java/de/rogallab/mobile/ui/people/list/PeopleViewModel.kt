package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class PeopleViewModel(
   private val _readModel: IPersonReadModel,
   private val _personUcDelete: PersonUcDelete,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<PeopleEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<PeopleEffect> by _effectDelegate {

   // Vorhandenen Scope und Transport verwenden; suspend-Aufrufe erhalten die Effect-Reihenfolge.
   private val _effects = EffectDispatcher<PeopleEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { PeopleEffect.ShowError(it) },
      _messageEffect = { PeopleEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _stateFlow = MutableStateFlow(PeopleUiState())
   val stateFlow: StateFlow<PeopleUiState> = _stateFlow.asStateFlow()
   private var _observeJob: Job? = null

   init {
      observePeople()
   }

   fun onIntent(intent: PeopleIntent) {
      Alog.d(TAG, "intent: $intent")
      when (intent) {
         PeopleIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observePeople()
            }
         PeopleIntent.Create -> _effects.launchEmit(PeopleEffect.NavigateTo(null))
         is PeopleIntent.Detail -> _effects.launchEmit(PeopleEffect.NavigateTo(intent.personId))
         is PeopleIntent.RequestRemove -> requestRemove(intent.personId)
         is PeopleIntent.ConfirmRemove -> confirmRemove(intent.personId)
      }
   }

   // Fehler vor dem Cleanup veröffentlichen; Retry wartet auf den vorherigen Collector.
   private fun observePeople() {
      val previousJob = _observeJob
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observeJob = viewModelScope.launch {
         previousJob?.cancelAndJoin()
         try {
            delay(_timing.delayRead)
            _readModel.observeListItems().collect { result: Result<List<PersonListItem>> ->
               currentCoroutineContext().ensureActive()
               result
                  .onSuccess { items ->
                     _stateFlow.update {
                        it.copy(listItems = items, isLoading = false, loadFailure = null)
                     }
                  }
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     Alog.e("<-PeopleViewModel", "Load failed", throwable)
                     _stateFlow.update {
                        it.copy(isLoading = false,
                           loadFailure = throwable.userMessageOr(_stringProvider.getString(R.string.error_people_observe), _stringProvider))
                     }
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Alog.e("<-PeopleViewModel", "Load failed", e)
            _stateFlow.update {
               it.copy(isLoading = false,
                  loadFailure = e.userMessageOr(_stringProvider.getString(R.string.error_people_observe), _stringProvider))
            }
         }
      }
   }


   // Ein Swipe fordert vor jeder Löschung eine Bestätigung an.
   private fun requestRemove(personId: String) {
      val item = findItem(personId) ?: return
      viewModelScope.launch {
         val message = _stringProvider.getString(
            R.string.message_person_remove_confirm,
            item.fullName,
         )
         val actionLabel = _stringProvider.getString(R.string.action_confirm)
         _effects.emit(PeopleEffect.ConfirmRemove(message, actionLabel, item.id))
      }
   }

   // Die bestätigte Action übergibt nur die ID; der Use Case lädt das Aggregat.
   private fun confirmRemove(personId: String) {
      val item = findItem(personId) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)

         _personUcDelete(item.id)
            .onSuccess {
               _effects.showMessage(R.string.message_person_removed, item.fullName)
            }
            .onFailure { throwable ->
               _effects.showError(throwable.userMessageOr(_stringProvider.getString(R.string.error_person_remove), _stringProvider), throwable)
            }
         // Bei Erfolg emittiert der ReadModel-Flow die Liste ohne diese Person.
      }
   }

   private fun findItem(personId: String): PersonListItem? {
      val item = _stateFlow.value.listItems.find { it.id == personId }
      if (item == null) _effects.launchShowError(R.string.error_person_not_found)
      return item
   }



   companion object { private const val TAG = "<-PeopleViewModel" }
}

/*
 * Didaktik und Lernziele
 *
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
 */
