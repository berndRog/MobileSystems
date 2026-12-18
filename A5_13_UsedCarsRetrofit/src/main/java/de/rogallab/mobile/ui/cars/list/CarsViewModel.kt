package de.rogallab.mobile.ui.cars.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.data.network.HttpRequestException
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

class CarsViewModel(
   private val readModel: ICarReadModel,
   private val repository: ICarRepository,
   private val strings: IStringProvider,
   effectDelegate: EffectDelegate<CarsEffect>,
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
   private var readJob: Job? = null

   fun onIntent(intent: CarsIntent) {
      Alog.d("<-CarsViewModel", "intent: $intent")
      when (intent) {
         CarsIntent.Read -> readCars()
         // Ein Doppelklick auf Retry startet keinen zweiten Abruf.
         CarsIntent.RetryLoad -> if (state.value.loadFailure != null && !state.value.isLoading) readCars()
         CarsIntent.Create -> effectsOut.launchEmit(CarsEffect.NavigateTo(null))
         is CarsIntent.Detail -> effectsOut.launchEmit(CarsEffect.NavigateTo(intent.carId))
         is CarsIntent.RequestRemove -> requestRemove(intent.carId)
         is CarsIntent.ConfirmRemove -> confirmRemove(intent.carId)
      }
   }

   private fun readCars() {
      // Ein neuer Abruf ersetzt den laufenden. Der abgebrochene Abruf
      // ändert den UiState nicht mehr.
      readJob?.cancel()
      // loadFailure bleibt stehen, bis ein Abruf gelingt.
      state.update { it.copy(isLoading = true) }
      readJob = viewModelScope.launch {
         readModel.selectListItems().onSuccess { items ->
            state.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
         }.onFailure { throwable ->
            Alog.e("<-CarsViewModel", "Failed to read cars", throwable)
            val fallback = strings.getString(R.string.error_cars_load)
            val message = throwable.userMessageOr(fallback, strings)
            // Die bisherige Liste bleibt im UiState.
            state.update { it.copy(loadFailure = message, isLoading = false) }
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

   private fun confirmRemove(id: String) {
      val item = findCar(id) ?: return
      viewModelScope.launch {
         repository.remove(id)
            .onSuccess {
               // Nach dem DELETE lädt die Liste neu. Scheitert nur das
               // Neuladen, ist das ein Ladefehler und kein Löschfehler.
               readCars()
               effectsOut.showMessage(R.string.message_car_removed, item.displayName)
            }
            .onFailure {
               val fallback = strings.getString(R.string.error_car_delete)
               // HTTP 409: Zum Auto gibt es noch Probefahrten.
               val message = if (it is HttpRequestException && it.code == 409) {
                  strings.getString(R.string.error_car_has_test_drives)
               } else {
                  it.userMessageOr(fallback, strings)
               }
               effectsOut.showError(message, it)
            }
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
 * Die Liste folgt demselben Muster wie die Personenliste. Jeder Read ruft die
 * fertigen Zeilen einmal vom Server ab. Löschen braucht eine Rückfrage,
 * danach einen Request.
 *
 * Ein Auto mit Probefahrten lässt sich nicht löschen. Die App prüft das nicht
 * vorher. Sie versucht es, und der Server lehnt mit HTTP 409 ab. So
 * entscheidet immer der aktuelle Stand auf dem Server, auch bei Änderungen
 * anderer Geräte.
 *
 * Lernziele
 * - Sie können einen abgelehnten Request als normalen Fall behandeln.
 * - Sie können begründen, warum der Server diese Regel prüft.
 */
