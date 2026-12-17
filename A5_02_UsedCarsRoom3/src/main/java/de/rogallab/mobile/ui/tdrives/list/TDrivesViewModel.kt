package de.rogallab.mobile.ui.tdrives.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TDrivesViewModel(
   private val readModel: ITDriveReadModel,
   private val repository: ITDriveRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<TDrivesEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<TDrivesEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { TDrivesEffect.ShowError(it) },
      _messageEffect = { TDrivesEffect.ShowMessage(it) },
      _tag = "<-TDrivesViewModel",
   )
   private val state = MutableStateFlow(TDrivesUiState())
   val stateFlow = state.asStateFlow()
   private var observation: Job? = null

   init {
      observeTDrives()
   }

   fun onIntent(intent: TDrivesIntent) {
      Alog.d("<-TDrivesViewModel", "intent: $intent")
      when (intent) {
         TDrivesIntent.RetryLoad -> if (state.value.loadFailure != null) observeTDrives()
         TDrivesIntent.Create -> effectsOut.launchEmit(TDrivesEffect.NavigateTo(null))
         is TDrivesIntent.Detail -> effectsOut.launchEmit(TDrivesEffect.NavigateTo(intent.tDriveId))
         is TDrivesIntent.RequestRemove -> requestRemove(intent.tDriveId)
         is TDrivesIntent.ConfirmRemove -> confirmRemove(intent.tDriveId)
      }
   }

   // Room beobachtet TDrive, Person und Car über dieselbe Abfrage.
   // So erscheinen auch geänderte Fahrer- und Fahrzeugnamen.
   private fun observeTDrives() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-TDrivesViewModel", "Failed to observe test drives", it)
               val message = strings.getString(R.string.error_test_drives_load)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findTDrive(id) ?: return
      effectsOut.launchEmit(
         TDrivesEffect.ConfirmRemove(
            message = strings.getString(R.string.message_test_drive_remove_confirm),
            actionLabel = strings.getString(R.string.action_confirm),
            tDriveId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      findTDrive(id) ?: return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_test_drive_removed) }
            .onFailure { effectsOut.showError(R.string.error_test_drive_delete, it) }
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findTDrive(id: String): TDriveListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_test_drive_not_found)
      return item
   }
}
