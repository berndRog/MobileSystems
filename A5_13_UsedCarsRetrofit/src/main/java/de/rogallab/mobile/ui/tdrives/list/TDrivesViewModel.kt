package de.rogallab.mobile.ui.tdrives.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.domain.usecases.TDriveUcDelete
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Liest über ITDriveReadModel und löscht über TDriveUcDelete.
// Das Listen-ViewModel benötigt kein Repository.
class TDrivesViewModel(
   private val _readModel: ITDriveReadModel,
   private val _tDriveUcDelete: TDriveUcDelete,
   private val _stringProvider: IStringProvider,
   private val _timing: AppTiming = AppTiming(),
   private val _effectDelegate: EffectDelegate<TDrivesEffect>,
) : ViewModel(), IEffectSource<TDrivesEffect> by _effectDelegate {

   // Vorhandenen Scope und Transport verwenden; suspend-Aufrufe erhalten die Effect-Reihenfolge.
   private val _effects = EffectDispatcher<TDrivesEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { TDrivesEffect.ShowError(it) },
      _messageEffect = { TDrivesEffect.ShowMessage(it) },
      _tag = "<-TDrivesViewModel",
   )

   private val _stateFlow = MutableStateFlow(TDrivesUiState())
   val stateFlow: StateFlow<TDrivesUiState> = _stateFlow.asStateFlow()

   private var _observeJob: Job? = null

   init {
      observeTDrives()
   }

   fun onIntent(intent: TDrivesIntent) {
      when (intent) {
         TDrivesIntent.RetryLoad ->
            if (!_stateFlow.value.isLoading && _stateFlow.value.loadFailure != null) {
               observeTDrives()
            }
         TDrivesIntent.Create -> _effects.launchEmit(TDrivesEffect.NavigateTo(null))
         is TDrivesIntent.Detail -> _effects.launchEmit(TDrivesEffect.NavigateTo(intent.tDriveId))
         is TDrivesIntent.RequestRemove -> requestRemove(intent.tDriveId)
         is TDrivesIntent.ConfirmRemove -> confirmRemove(intent.tDriveId)
      }
   }

   // Der ReadModel-Flow emittiert bei Änderungen an TDrive, Person oder Car erneut,
   // damit Fahrer- und Fahrzeugnamen aktuell bleiben.
   private fun observeTDrives() {
      val previousJob = _observeJob
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observeJob = viewModelScope.launch {
         previousJob?.cancelAndJoin()
         try {
            delay(_timing.delayRead)
            _readModel.observeListItems().collect { result: Result<List<TDriveListItem>> ->
               currentCoroutineContext().ensureActive()
               result
                  .onSuccess { items ->
                     _stateFlow.update {
                        it.copy(tDrives = items, isLoading = false, loadFailure = null)
                     }
                  }
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     Alog.e("<-TDrivesViewModel", "Load failed", throwable)
                     _stateFlow.update {
                        it.copy(isLoading = false,
                           loadFailure = throwable.userMessageOr(_stringProvider.getString(R.string.error_test_drives_load), _stringProvider))
                     }
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Alog.e("<-TDrivesViewModel", "Load failed", e)
            _stateFlow.update {
               it.copy(isLoading = false,
                  loadFailure = e.userMessageOr(_stringProvider.getString(R.string.error_test_drives_load), _stringProvider))
            }
         }
      }
   }


   // Ein Swipe fordert vor jeder Löschung eine Bestätigung an.
   private fun requestRemove(tDriveId: String) {
      val item = findItem(tDriveId) ?: return
      viewModelScope.launch {
         _effects.emit(TDrivesEffect.ConfirmRemove(
               message = _stringProvider.getString(R.string.message_test_drive_remove_confirm),
               actionLabel = _stringProvider.getString(R.string.action_confirm),
               tDriveId = item.id,
            ))
      }
   }

   // Die bestätigte Action übergibt nur die ID; der Use Case lädt das Aggregat.
   private fun confirmRemove(tDriveId: String) {
      val item = findItem(tDriveId) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)
         _tDriveUcDelete(item.id)
            .onFailure { throwable ->
               _effects.showError(throwable.userMessageOr(_stringProvider.getString(R.string.error_test_drive_delete), _stringProvider), throwable)
            }
         // Der ReadModel-Flow aktualisiert die Liste nach erfolgreicher Löschung.
      }
   }

   private fun findItem(tDriveId: String): TDriveListItem? {
      val item = _stateFlow.value.tDrives.find { it.id == tDriveId }
      if (item == null) _effects.launchShowError(R.string.error_test_drive_not_found)
      return item
   }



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
