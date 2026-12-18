package de.rogallab.mobile.ui.tdrives.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TDrivesViewModel(
   private val readModel: ITDriveReadModel,
   private val repository: ITDriveRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<TDrivesEffect>,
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
   private var readJob: Job? = null

   fun onIntent(intent: TDrivesIntent) {
      Alog.d("<-TDrivesViewModel", "intent: $intent")
      when (intent) {
         TDrivesIntent.Read -> readTDrives()
         // Ein Doppelklick auf Retry startet keinen zweiten Abruf.
         TDrivesIntent.RetryLoad -> if (state.value.loadFailure != null && !state.value.isLoading) readTDrives()
         TDrivesIntent.Create -> effectsOut.launchEmit(TDrivesEffect.NavigateTo(null))
         is TDrivesIntent.Detail -> effectsOut.launchEmit(TDrivesEffect.NavigateTo(intent.tDriveId))
         is TDrivesIntent.RequestRemove -> requestRemove(intent.tDriveId)
         is TDrivesIntent.ConfirmRemove -> confirmRemove(intent.tDriveId)
      }
   }

   private fun readTDrives() {
      // Ein neuer Abruf ersetzt den laufenden. Der abgebrochene Abruf
      // ändert den UiState nicht mehr.
      readJob?.cancel()
      // loadFailure bleibt stehen, bis ein Abruf gelingt.
      state.update { it.copy(isLoading = true) }
      readJob = viewModelScope.launch {
         readModel.selectListItems().onSuccess { items ->
            state.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
         }.onFailure { throwable ->
            Alog.e("<-TDrivesViewModel", "Failed to read tDrives", throwable)
            val fallback = strings.getString(R.string.error_test_drives_load)
            val message = throwable.userMessageOr(fallback, strings)
            // Die bisherige Liste bleibt im UiState.
            state.update { it.copy(loadFailure = message, isLoading = false) }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findTDrive(id) ?: return
      effectsOut.launchEmit(
         TDrivesEffect.ConfirmRemove(
            message = strings.getString(R.string.message_test_drive_remove_confirm, item.carDisplayName),
            actionLabel = strings.getString(R.string.action_confirm),
            tDriveId = item.id,
         ),
      )
   }

   private fun confirmRemove(id: String) {
      val item = findTDrive(id) ?: return
      viewModelScope.launch {
         repository.remove(id)
            .onSuccess {
               // Nach dem DELETE lädt die Liste neu. Scheitert nur das
               // Neuladen, ist das ein Ladefehler und kein Löschfehler.
               readTDrives()
               effectsOut.showMessage(R.string.message_test_drive_removed, item.carDisplayName)
            }
            .onFailure {
               val fallback = strings.getString(R.string.error_test_drive_delete)
               effectsOut.showError(it.userMessageOr(fallback, strings), it)
            }
      }
   }
   // Die Liste kann sich seit der Geste geändert haben.
   private fun findTDrive(id: String): TDriveListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_test_drive_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste zeigt die Namen von Fahrer und Auto. Der Server liefert sie in
 * jeder Zeile mit. Das ViewModel braucht deshalb keine eigenen Listen für
 * Personen und Autos.
 *
 * Ändert jemand einen Namen, zeigt die Liste ihn beim nächsten Read. Anders
 * als in A5_02 meldet niemand die Änderung von selbst.
 *
 * Lernziele
 * - Sie können eine Liste aus fertigen Zeilen des Servers aufbauen.
 */
