package de.rogallab.mobile.ui.cars.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CarsViewModel(
   private val readModel: ICarReadModel,
   private val repository: ICarRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<CarsEffect>,
   private val timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<CarsEffect> by effectDelegate {
   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { CarsEffect.ShowError(it) },
      _messageEffect = { CarsEffect.ShowMessage(it) },
      _tag = "<-CarsViewModel",
   )
   private val state = MutableStateFlow(CarsUiState())
   val stateFlow = state.asStateFlow()
   private var observation: Job? = null

   init {
      observeCars()
   }

   fun onIntent(intent: CarsIntent) {
      Alog.d("<-CarsViewModel", "intent: $intent")
      when (intent) {
         CarsIntent.RetryLoad -> if (state.value.loadFailure != null) observeCars()
         CarsIntent.Create -> effectsOut.launchEmit(CarsEffect.NavigateTo(null))
         is CarsIntent.Detail -> effectsOut.launchEmit(CarsEffect.NavigateTo(intent.carId))
         is CarsIntent.RequestRemove -> requestRemove(intent.carId)
         is CarsIntent.ConfirmRemove -> confirmRemove(intent.carId)
      }
   }

   private fun observeCars() {
      // Retry beendet zuerst die alte Beobachtung.
      observation?.cancel()
      state.update { it.copy(isLoading = true, loadFailure = null) }
      observation = viewModelScope.launch {
         delay(timing.delayRead)
         readModel.observeListItems().collect { result ->
            result.onSuccess { items ->
               state.update { it.copy(listItems = items, isLoading = false) }
            }.onFailure {
               Alog.e("<-CarsViewModel", "Failed to observe cars", it)
               val message = strings.getString(R.string.error_cars_load)
               state.update { it.copy(loadFailure = message, isLoading = false) }
            }
         }
      }
   }

   private fun requestRemove(id: String) {
      val item = findCar(id) ?: return
      effectsOut.launchEmit(
         CarsEffect.ConfirmRemove(
            message = strings.getString(R.string.message_car_remove_confirm, item.displayName),
            actionLabel = strings.getString(R.string.action_confirm),
            carId = item.id,
         ),
      )
   }

   // Solange es Probefahrten gibt, lehnt Room das Löschen ab. Die Meldung nennt
   // diesen Grund.
   private fun confirmRemove(id: String) {
      val item = findCar(id) ?: return
      viewModelScope.launch {
         delay(timing.delayWrite)
         repository.remove(id)
            .onSuccess { effectsOut.showMessage(R.string.message_car_removed, item.displayName) }
            .onFailure { effectsOut.showError(R.string.error_car_delete, it) }
      }
   }

   // Die Liste kann sich seit der Geste geändert haben.
   private fun findCar(id: String): CarListItem? {
      val item = state.value.listItems.find { it.id == id }
      if (item == null) effectsOut.launchShowMessage(R.string.error_car_not_found)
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
