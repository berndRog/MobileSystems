package de.rogallab.mobile.ui.cars.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.repositories.ICarRepository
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

class CarsViewModel(
   private val _readModel: ICarReadModel,
   private val _repository: ICarRepository,
   private val _strings: IStringProvider,
   effectDelegate: EffectDelegate<CarsEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<CarsEffect> by effectDelegate {
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { CarsEffect.ShowError(it) },
      _messageEffect = { CarsEffect.ShowMessage(it) },
      _tag = "<-CarsViewModel",
   )
   private val _stateFlow = MutableStateFlow(CarsUiState())
   val stateFlow = _stateFlow.asStateFlow()
   private var _observation: Job? = null

   init {
      observeCars()
   }

   fun onIntent(intent: CarsIntent) {
      Alog.d("<-CarsViewModel", "intent: $intent")
      when (intent) {
         CarsIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null) observeCars()
         CarsIntent.Create -> _effects.launchEmit(CarsEffect.NavigateTo(null))
         is CarsIntent.Update -> _effects.launchEmit(CarsEffect.NavigateTo(intent.carId))
         is CarsIntent.RequestRemove -> requestRemove(intent.carId)
         is CarsIntent.ConfirmRemove -> confirmRemove(intent.carId)
      }
   }

   private fun observeCars() {
      // Retry beendet zuerst die alte Beobachtung.
      _observation?.cancel()
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      _observation = viewModelScope.launch {
         delay(_timing.delayRead)
         _readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-CarsViewModel", "Failed to observe cars", it)
               val message = _strings.getString(R.string.error_cars_observe)
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findCar(id) ?: return
      _effects.launchEmit(
         CarsEffect.ConfirmRemove(
            message = _strings.getString(R.string.message_car_remove_confirm, item.displayName),
            actionLabel = _strings.getString(R.string.action_confirm),
            carId = item.id,
         ),
      )
   }

   // Solange es Probefahrten gibt, lehnt Room das Löschen ab. Die Meldung nennt
   // diesen Grund.
   private fun confirmRemove(id: String) {
      val item = findCar(id) ?: return
      viewModelScope.launch {
         delay(_timing.delayWrite)
         _repository.remove(id)
            .onSuccess { _effects.showMessage(R.string.message_car_removed, item.displayName) }
            .onFailure { _effects.showError(R.string.error_car_remove, it) }
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findCar(id: String): CarListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      if (item == null) _effects.launchShowError(R.string.error_car_not_found)
      return item
   }
}

/*
 * Didaktik
 * Die Liste folgt demselben Muster wie die Personenliste. Das ViewModel
 * beobachtet ein ReadModel. Löschen braucht eine Rückfrage, danach einen Write.
 *
 * Neu ist ein Fehler, der zum normalen Ablauf gehört. Ein Auto mit Probefahrten
 * lässt sich nicht löschen. Die App prüft das nicht vorher. Sie versucht es,
 * und die Datenbank lehnt ab. So entscheidet immer der aktuelle Stand der
 * Daten.
 *
 * Das Ergebnis kommt als Result.failure an. Die Liste bleibt unverändert, weil
 * Room keine neue Liste sendet.
 *
 * Lernziele
 * - Sie können einen abgelehnten Write als normalen Fall behandeln.
 * - Sie können begründen, warum die Datenbank diese Regel prüft.
 */
