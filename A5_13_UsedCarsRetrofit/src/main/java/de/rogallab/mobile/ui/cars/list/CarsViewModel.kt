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
   private val _readModel: ICarReadModel,      // Liste lesen: fertige Einträge (ReadModel)
   private val _repository: ICarRepository,    // Auto löschen (Webservice)
   private val _strings: IStringProvider,      // Texte aus Ressourcen, ohne Context
   effectDelegate: EffectDelegate<CarsEffect>, // Effects; by reicht sie weiter
) : ViewModel(), IEffectSource<CarsEffect> by effectDelegate {
   // Strings auflösen, Fehler loggen, Effect senden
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
   private var _readJob: Job? = null // laufender Abruf: ein neuer ersetzt ihn

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: CarsIntent) {
      Alog.d("<-CarsViewModel", "intent: $intent")
      when (intent) {
         CarsIntent.Read -> readCars()
         // Retry nur nach einem Fehler, nicht doppelt
         CarsIntent.RetryLoad -> if (_stateFlow.value.loadFailure != null && !_stateFlow.value.isLoading) readCars()
         // ViewModel navigiert nicht: meldet das Ziel (null = neues Auto)
         CarsIntent.Create -> _effects.launchEmit(CarsEffect.NavigateTo(null))
         is CarsIntent.Update -> _effects.launchEmit(CarsEffect.NavigateTo(intent.carId))
         // zwei Schritte: erst Rückfrage, dann löschen (Wischen passiert leicht)
         is CarsIntent.RequestRemove -> requestRemove(intent.carId)
         is CarsIntent.ConfirmRemove -> confirmRemove(intent.carId)
      }
   }

   private fun readCars() {
      _readJob?.cancel() // abgebrochener Abruf ändert den UiState nicht mehr
      _stateFlow.update { it.copy(isLoading = true) } // loadFailure bleibt bis zum Erfolg
      _readJob = viewModelScope.launch {
         _readModel.selectListItems()
            .onSuccess { items ->
               _stateFlow.update { it.copy(listItems = items, isLoading = false, loadFailure = null) }
            }
            .onFailure { throwable ->
               Alog.e("<-CarsViewModel", "Failed to read cars", throwable)
               val fallback = _strings.getString(R.string.error_cars_observe)
               val message = throwable.userMessageOr(fallback, _strings)
               // bisherige Liste bleibt im UiState
               _stateFlow.update { it.copy(loadFailure = message, isLoading = false) }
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

   private fun confirmRemove(id: String) {
      val item = findCar(id) ?: return
      viewModelScope.launch {
         _repository.remove(id)
            .onSuccess {
               // nach DELETE neu laden; scheitert nur das, ist es ein Ladefehler
               readCars()
               _effects.showMessage(R.string.message_car_removed, item.displayName)
            }
            .onFailure {
               val fallback = _strings.getString(R.string.error_car_remove)
               // HTTP 409: zum Auto gibt es noch Probefahrten
               val message = if (it is HttpRequestException && it.code == 409) {
                  _strings.getString(R.string.error_car_has_tdrives)
               } else {
                  it.userMessageOr(fallback, _strings)
               }
               _effects.showError(message, it)
            }
      }
   }

   // Liste kann sich seit der Geste geändert haben
   private fun findCar(id: String): CarListItem? {
      val item = _stateFlow.value.listItems.find { it.id == id }
      // noch keine Coroutine: launchShowError startet eine
      if (item == null) _effects.launchShowError(R.string.error_car_not_found)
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
