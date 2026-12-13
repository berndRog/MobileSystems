package de.rogallab.mobile.ui.cars.input_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.usecases.CarUcCreate
import de.rogallab.mobile.domain.usecases.CarUcUpdate
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.images.IImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageChange
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.ui.cars.input_detail.comp.CarForm
import de.rogallab.mobile.ui.people.create_detail.BackReason
import kotlinx.coroutines.CoroutineStart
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
import de.rogallab.mobile.shared.R as SharedR

class CarViewModel(
   val carId: String?,
   private val _carRepository: ICarRepository,
   private val _personReadModel: IPersonReadModel,
   private val _stringProvider: IStringProvider,
   private val _validator: CarValidator,
   private val _images: IImageEditDelegate,
   private val _carUcCreate: CarUcCreate,
   private val _carUcUpdate: CarUcUpdate,
   private val _effectDelegate: EffectDelegate<CarEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<CarEffect> by _effectDelegate {

   // Vorhandenen Scope und Transport verwenden; suspend-Aufrufe erhalten die Effect-Reihenfolge.
   private val _effects = EffectDispatcher<CarEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { CarEffect.ShowError(it) },
      _messageEffect = { CarEffect.ShowMessage(it) },
      _tag = "<-CarViewModel",
   )

   private val _carId = carId?.takeUnless(String::isBlank)
   private val _isNew = _carId == null
   // Weitere Aktionen blockieren, bis die Navigation den Closing-Effect verarbeitet.
   private var _isClosing = false
   private var _peopleJob: Job? = null

   // Ein neues Fahrzeug startet mit leerem Formular; ein vorhandenes wird zuerst geladen.
   private val _initialState =
      if (_isNew) CarUiState(form = CarForm(), isNew = true)
      else CarUiState(isNew = false, isLoading = true)

   private val _stateFlow = MutableStateFlow(_initialState)
   val stateFlow: StateFlow<CarUiState> = _stateFlow.asStateFlow()

   init {
      observePeople()
      if (_isNew) _images.start(emptyList())
      else loadCar(_carId!!)
   }

   fun onIntent(intent: CarIntent) {
      // Text- und Auswahländerungen bleiben während der Bildverarbeitung möglich.
      if ((_stateFlow.value.isSaving || _isClosing) &&
         (intent is CarIntent.ManufacturerChanged ||
            intent is CarIntent.ModelChanged ||
            intent is CarIntent.PriceChanged ||
            intent is CarIntent.SellerChanged)) return

      when (intent) {
         is CarIntent.ManufacturerChanged -> changeManufacturer(intent.value)

         is CarIntent.ModelChanged -> changeModel(intent.value)

         is CarIntent.PriceChanged -> changePrice(intent.value)

         is CarIntent.SellerChanged -> changeSeller(intent.personId)

         is CarIntent.GalleryImagesSelected ->
            storeGalleryImages(intent.sourceUris)

         is CarIntent.CameraImageTaken ->
            storeCameraImage(intent.imagePath)

         is CarIntent.ImageRemoved ->
            removeImage(intent.imagePath)

         is CarIntent.ImageFailed ->
            _effects.launchShowError(intent.message)

         CarIntent.RetryLoad ->
            if (!_isClosing && !_isNew && !_stateFlow.value.isLoading &&
               _stateFlow.value.loadFailure is CarLoadFailure.Failed) {
               loadCar(_carId!!)
            }
         CarIntent.RetryPeople ->
            if (!_isClosing && !_stateFlow.value.isPeopleLoading && _stateFlow.value.peopleLoadFailure != null) {
               observePeople()
            }
         CarIntent.Save -> save()
         CarIntent.Cancel -> cancel()
      }
   }

   // Retry wird durch isLoading geschützt; das ViewModel bearbeitet stets die ursprüngliche ID.
   private fun loadCar(id: String) {
      _stateFlow.update { it.copy(isLoading = true, loadFailure = null) }
      viewModelScope.launch {
         try {
            delay(_timing.delayRead)
            val car = _carRepository.findById(id).getOrThrow()
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            if (car == null) {
               _stateFlow.update {
                  it.copy(isLoading = false, loadFailure = CarLoadFailure.NotFound(
                     _stringProvider.getString(R.string.error_car_not_found)))
               }
            } else {
               _images.start(car.imagePaths)
               _stateFlow.update {
                  it.copy(form = car.toCarForm(),
                     isLoading = false, loadFailure = null)
               }
            }
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            Alog.e("<-CarViewModel", "Load failed", e)
            _stateFlow.update {
               it.copy(isLoading = false, loadFailure = CarLoadFailure.Failed(
                  e.userMessageOr(_stringProvider.getString(R.string.error_car_load), _stringProvider)))
            }
         }
      }
   }

   // Auswahländerungen dürfen das bearbeitete Formular nicht erneut laden.
   private fun observePeople() {
      val previousJob = _peopleJob
      // Loading vor launch setzen: Wiederholte Retry-Intents können keinen weiteren Versuch starten.
      _stateFlow.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      _peopleJob = viewModelScope.launch {
         previousJob?.cancelAndJoin()
         try {
            delay(_timing.delayRead)
            _personReadModel.observeSelectItems().collect { result: Result<List<PersonSelectItem>> ->
               currentCoroutineContext().ensureActive()
               if (_isClosing) return@collect
               result
                  .onSuccess { items ->
                     _stateFlow.update {
                        it.copy(people = items, isPeopleLoading = false, peopleLoadFailure = null)
                     }
                  }
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     Alog.e("<-CarViewModel", "Load failed", throwable)
                     _stateFlow.update {
                        it.copy(isPeopleLoading = false,
                           peopleLoadFailure = throwable.userMessageOr(_stringProvider.getString(R.string.error_people_load), _stringProvider))
                     }
                     // Diesen Collector beenden, nicht einen möglicherweise neueren Job im Feld.
                     currentCoroutineContext().cancel()
                     currentCoroutineContext().ensureActive()
                  }
            }
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            Alog.e("<-CarViewModel", "Load failed", e)
            // Auch einen Flow behandeln, der wirft statt Result.failure zu emittieren.
            _stateFlow.update {
               it.copy(isPeopleLoading = false,
                  peopleLoadFailure = e.userMessageOr(_stringProvider.getString(R.string.error_people_load), _stringProvider))
            }
         }
      }
   }

   // Rohe Eingaben unverändert speichern; Normalisierung erfolgt bei Save.
   private fun changeManufacturer(manufacturer: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(manufacturer = manufacturer))
      }

   private fun changeModel(model: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(model = model))
      }

   private fun changePrice(priceInput: String) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(priceInput = priceInput))
      }

   private fun changeSeller(personId: String?) =
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(personId = personId))
      }

   private fun changeImagePaths(imagePaths: List<String>) {
      if (_stateFlow.value.isSaving || _isClosing) return
      _stateFlow.update { state ->
         state.copy(form = state.form.copy(imagePaths = imagePaths))
      }
   }

   // Alle Bildeinstiege laufen wie die übrigen UI-Intents auf Main.
   private fun beginImageChange(): Boolean {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) return false
      _stateFlow.update { it.copy(isEditingImages = true) }
      return true
   }

   private fun changeImages(operation: suspend () -> Result<ImageChange>) {
      if (!beginImageChange()) return
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            operation()
               .onSuccess { change ->
                  currentCoroutineContext().ensureActive()
                  change.paths?.let { paths -> changeImagePaths(paths) }
                  if (change.failedImports > 0) {
                     _effects.showError(SharedR.string.error_image_save)
                  }
               }
               .onFailure { error ->
                  currentCoroutineContext().ensureActive()
                  if (error is CancellationException) throw error
                  _effects.showError(SharedR.string.error_image_save, error)
               }
         } finally {
            _stateFlow.update { it.copy(isEditingImages = false) }
         }
      }
   }

   private fun storeGalleryImages(uris: List<Uri>) {
      if (uris.isNotEmpty()) changeImages { _images.importGallery(uris) }
   }

   private fun storeCameraImage(path: String) {
      val state = _stateFlow.value
      if (state.isEditingImages || state.isSaving || state.isLoading ||
         state.loadFailure != null || _isClosing) {
         viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            _images.rejectCamera(path).onFailure { error ->
               if (error is CancellationException) throw error
               if (!_isClosing) _effects.showError(SharedR.string.error_image_save)
            }
         }
      } else changeImages { _images.acceptCamera(path) }
   }

   private fun removeImage(path: String) = changeImages { _images.remove(path) }

   private fun save() {
      val state = _stateFlow.value
      if (state.isSaving || state.isEditingImages || _isClosing || state.isLoading || state.loadFailure != null) return

      // Dieser unveränderbare Stand ist die einzige Eingabe der Schreiboperation.
      val form = state.form.normalized().copy(imagePaths = state.form.imagePaths.toList())
      _stateFlow.update { it.copy(form = form) }
      val error = _validator.validateCar(form)
      if (error != null) {
         _effects.launchShowError(error)
         return
      }
      val car: Car = form.toCar()

      // Den Versuch synchron markieren, bevor die Coroutine eingeplant werden kann.
      _stateFlow.update { it.copy(isSaving = true) }
      // try/finally sofort betreten, auch wenn der Scope vor dem Dispatch abgebrochen wird.
      viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
         try {
            currentCoroutineContext().ensureActive()
            delay(_timing.delayWrite)
            val result =
               if (_isNew) _carUcCreate(car)
               else _carUcUpdate(car)

            result.getOrThrow()
            currentCoroutineContext().ensureActive()
            _isClosing = true
            _effects.showMessage(R.string.message_car_saved, car.displayName)
            _effects.emit(CarEffect.NavigateBack(BackReason.Save))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (_isClosing) return@launch
            _effects.showError(e.userMessageOr(_stringProvider.getString(R.string.error_car_save), _stringProvider), e)
         } finally {
            _stateFlow.update { it.copy(isSaving = false) }
         }
      }
   }

   private fun cancel() {
      if (_stateFlow.value.isSaving || _stateFlow.value.isEditingImages || _isClosing) return
      // Nach akzeptiertem Cancel darf Save nicht mit der ausstehenden Navigation konkurrieren.
      _isClosing = true
      viewModelScope.launch {
         try {
            _images.discard().getOrThrow()
            _effects.emit(CarEffect.NavigateBack(BackReason.Cancel))
         } catch (e: CancellationException) {
            throw e
         } catch (e: Exception) {
            _isClosing = false
            _effects.showError(SharedR.string.error_image_save, e)
         }
      }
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
