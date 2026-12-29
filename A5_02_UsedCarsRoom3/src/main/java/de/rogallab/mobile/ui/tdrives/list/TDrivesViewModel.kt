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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TDrivesViewModel(
   private val _readModel: ITDriveReadModel,
   private val _repository: ITDriveRepository,
   private val _strings: IStringProvider,
   effectDelegate: EffectDelegate<TDrivesEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<TDrivesEffect> by effectDelegate {
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { TDrivesEffect.ShowError(it) },
      _messageEffect = { TDrivesEffect.ShowMessage(it) },
      _tag = "<-TDrivesViewModel",
   )
   private val _stateFlow = MutableStateFlow(TDrivesUiState())
   val stateFlow = _stateFlow.asStateFlow()
   private var _observation: Job? = null

   init {
      observeTDrives()
   }

   fun onIntent(intent: TDrivesIntent) {
      Alog.d("<-TDrivesViewModel", "intent: $intent")
      when (intent) {
         TDrivesIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observeTDrives()
         TDrivesIntent.Create -> _effects.launchEmit(TDrivesEffect.NavigateTo(null))
         is TDrivesIntent.Update -> _effects.launchEmit(TDrivesEffect.NavigateTo(intent.tDriveId))
         is TDrivesIntent.RequestRemove -> requestRemove(intent.tDriveId)
         is TDrivesIntent.ConfirmRemove -> confirmRemove(intent.tDriveId)
      }
   }

   // Room beobachtet alle drei Tabellen der Abfrage. So erscheinen auch
   // geänderte Namen von Fahrer und Auto.
   private fun observeTDrives() {
      // Retry beendet zuerst die alte Beobachtung.
      _observation?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observation = viewModelScope.launch {
         delay(_timing.delayRead)
         _readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-TDrivesViewModel", "Failed to observe test drives", it)
               val message = _strings.getString(R.string.error_tdrives_observe)
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findTDrive(id) ?: return
      _effects.launchEmit(
         TDrivesEffect.ConfirmRemove(
            message = _strings.getString(R.string.message_tdrive_remove_confirm),
            actionLabel = _strings.getString(R.string.action_confirm),
            tDriveId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      findTDrive(id) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)
         _repository.remove(id)
            .onSuccess { _effects.showMessage(R.string.message_tdrive_removed) }
            .onFailure { _effects.showError(R.string.error_tdrive_remove, it) }
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findTDrive(id: String): TDriveListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      if (item == null) _effects.launchShowError(R.string.error_tdrive_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste folgt dem Muster der Personenliste. Das ViewModel beobachtet ein
 * ReadModel. Löschen braucht eine Rückfrage, danach einen Write.
 *
 * Neu ist die Quelle der Zeilen. TDriveListItem entsteht durch einen JOIN über
 * drei Tabellen. Die Liste zeigt deshalb Namen statt IDs. Ändert jemand den
 * Namen einer Person, sendet Room auch hier eine neue Liste.
 *
 * Eine Probefahrt hat keinen eigenen Namen. Rückfrage und Meldung nennen
 * deshalb keinen.
 *
 * Lernziele
 * - Sie können eine Liste aus einem JOIN über drei Tabellen beobachten.
 */
