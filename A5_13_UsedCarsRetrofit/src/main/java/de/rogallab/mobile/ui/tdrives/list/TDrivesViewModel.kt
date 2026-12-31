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
   private val _readModel: ITDriveReadModel,      // Liste lesen: fertige Einträge (ReadModel)
   private val _repository: ITDriveRepository,    // Probefahrt löschen (Webservice)
   private val _strings: IStringProvider,         // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<TDrivesEffect>, // Effects; by reicht sie weiter
) : ViewModel(), IEffectSource<TDrivesEffect> by effectDelegate {
   // Strings auflösen, Fehler loggen, Effect senden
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
   private var _readJob: Job? = null // laufender Abruf: ein neuer ersetzt ihn

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: TDrivesIntent) {
      Alog.d("<-TDrivesViewModel", "intent: $intent")
      when (intent) {
         TDrivesIntent.Read -> readTDrives()
         // Retry nur nach einem Fehler, nicht doppelt
         TDrivesIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null && !_stateFlow.value.isLoading) readTDrives()
         // ViewModel navigiert nicht: meldet das Ziel (null = neue Probefahrt)
         TDrivesIntent.Create -> _effects.launchEmit(TDrivesEffect.NavigateTo(null))
         is TDrivesIntent.Update -> _effects.launchEmit(TDrivesEffect.NavigateTo(intent.tDriveId))
         // zwei Schritte: erst Rückfrage, dann löschen (Wischen passiert leicht)
         is TDrivesIntent.RequestRemove -> requestRemove(intent.tDriveId)
         is TDrivesIntent.ConfirmRemove -> confirmRemove(intent.tDriveId)
      }
   }

   private fun readTDrives() {
      _readJob?.cancel() // abgebrochener Abruf ändert den UiState nicht mehr
      _stateFlow.update { it.copy(isLoading = true) } // loadFailure bleibt bis zum Erfolg
      _readJob = viewModelScope.launch {
         _readModel.selectListItems()
            .onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
            }
            .onFailure { throwable ->
               Alog.e("<-TDrivesViewModel", "Failed to read test drives", throwable)
               val fallback = _strings.getString(R.string.error_tdrives_observe)
               val message = throwable.userMessageOr(fallback, _strings)
               // bisherige Liste bleibt im UiState
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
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
         _repository.remove(id)
            .onSuccess {
               // nach DELETE neu laden; scheitert nur das, ist es ein Ladefehler
               readTDrives()
               _effects.showMessage(R.string.message_tdrive_removed)
            }
            .onFailure {
               val fallback = _strings.getString(R.string.error_tdrive_remove)
               _effects.showError(it.userMessageOr(fallback, _strings), it)
            }
      }
   }

   // Liste kann sich seit der Geste geändert haben
   private fun findTDrive(id: String): TDriveListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      // noch keine Coroutine: launchShowError startet eine
      if (item == null) _effects.launchShowError(R.string.error_tdrive_not_found)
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
 * Eine Probefahrt hat keinen eigenen Namen. Rückfrage und Meldung nennen
 * deshalb keinen.
 *
 * Lernziele
 * - Sie können eine Liste aus fertigen Zeilen des Servers aufbauen.
 */
