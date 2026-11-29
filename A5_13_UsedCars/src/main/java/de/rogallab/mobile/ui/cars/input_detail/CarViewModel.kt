package de.rogallab.mobile.ui.cars.input_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import de.rogallab.mobile.AppTiming
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.ICarRepository
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.ui.people.create_detail.BackReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class CarViewModel(
   val carId: String?,
   private val _carRepository: ICarRepository,
   private val _personRepository: IPersonRepository,
   private val _stringProvider: IStringProvider,
   private val _validator: CarValidator,
   private val _imageFileStorage: IImageFileStorage,
   private val _imageEdit: IImageEdit,
   private val _effectDelegate: EffectDelegate<CarEffect>,
   private val _timing: AppTiming = AppTiming(),
) : ViewModel(), IEffectSource<CarEffect> by _effectDelegate {

   // Reuse the existing scope and transport; suspend calls preserve effect order.
   private val _effects = EffectDispatcher<CarEffect>(
      _scope = viewModelScope,
      _effectDelegate = _effectDelegate,
      _stringProvider = _stringProvider,
      _errorEffect = { CarEffect.ShowError(it) },
      _messageEffect = { CarEffect.ShowMessage(it) },
      _tag = TAG,
   )

   private val _carId = carId?.takeUnless(String::isBlank)
   private val _isNew = _carId == null
   private var _isSaving = false
   private var _isClosing = false

   private val _stateFlow: MutableStateFlow<CarUiState> = MutableStateFlow(
      if (_isNew) {
         CarUiState(
            car = Car(id = java.util.UUID.randomUUID().toString()),
            isNew = true,
         )
      }
      else {
         CarUiState(isNew = false, isLoading = true)
      }
   )
   val stateFlow: StateFlow<CarUiState> = _stateFlow.asStateFlow()

   init {
      observePeople()
      if (_isNew) {
         _imageEdit.start(emptyList())
      }
      else {
         loadCar(_carId!!)
      }
   }

   fun onIntent(intent: CarIntent) {
      if ((_isSaving || _isClosing) &&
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

         CarIntent.Save -> save()
         CarIntent.Cancel -> cancel()
      }
   }

   private fun observePeople() {
      viewModelScope.launch {
         delay(_timing.delayRead)

         _personRepository.observeAll().collect { result ->
            result
               .onSuccess { people ->
                  _stateFlow.update { state: CarUiState ->
                     state.copy(people = people)
                  }
               }
               .onFailure { throwable ->
                  val fallback =
                     _stringProvider.getString(R.string.error_people_load)
                  _effects.showError(throwable.userMessageOr(fallback, _stringProvider), throwable)
               }
         }
      }
   }

   private fun loadCar(id: String) {
      viewModelScope.launch {
         delay(_timing.delayRead)

         _carRepository.findById(id)
            .onSuccess { car ->
               if (car == null) {
                  _stateFlow.update { state: CarUiState ->
                     state.copy(isLoading = false)
                  }
                  _effects.showError(R.string.error_car_not_found)
               }
               else {
                  // The shared delegate remembers the persisted images as the
                  // original selection of this edit session.
                  _imageEdit.start(car.imagePaths)

                  _stateFlow.update { state: CarUiState ->
                     state.copy(
                        car = car,
                        priceInput = car.price?.toString().orEmpty(),
                        isLoading = false,
                     )
                  }
               }
            }
            .onFailure { throwable ->
               _stateFlow.update { state: CarUiState ->
                  state.copy(isLoading = false)
               }
               val fallback = _stringProvider.getString(R.string.error_car_load)
               _effects.showError(throwable.userMessageOr(fallback, _stringProvider), throwable)
            }
      }
   }

   private fun changeManufacturer(manufacturer: String) =
      _stateFlow.update { state ->
         val car = state.car ?: return@update state
         state.copy(car = car.copy(manufacturer = manufacturer))
      }

   private fun changeModel(model: String) =
      _stateFlow.update { state ->
         val car = state.car ?: return@update state
         state.copy(car = car.copy(model = model))
      }

   private fun changePrice(priceInput: String) =
      _stateFlow.update { state ->
         state.copy(priceInput = priceInput)
      }

   private fun changeSeller(personId: String?) =
      _stateFlow.update { state ->
         val car = state.car ?: return@update state
         state.copy(car = car.copy(personId = personId))
      }

   private fun changeImagePaths(imagePaths: List<String>) {
      if (_isSaving || _isClosing) return
      _stateFlow.update { state ->
         val car = state.car ?: return@update state
         state.copy(car = car.copy(imagePaths = imagePaths))
      }
   }

   // Copies Photo Picker Uris with the shared storage service. The UI never
   // turns external Uris into persistent entity data itself.
   private fun storeGalleryImages(sourceUris: List<Uri>) {
      if (sourceUris.isEmpty()) return

      viewModelScope.launch {
         val imagePaths = mutableListOf<String>()
         var copyFailed = false

         sourceUris.forEach { sourceUri ->
            _imageFileStorage
               .copyImageToAppStorage(sourceUri)
               .onSuccess { imagePath -> imagePaths += imagePath }
               .onFailure { copyFailed = true }
         }

         if (imagePaths.isNotEmpty()) {
            addImages(imagePaths)
         }

         if (copyFailed) {
            _effects.showError(SharedR.string.error_image_save)
         }
      }
   }

   // CameraPickerHandler has already created and confirmed the private file.
   private fun storeCameraImage(imagePath: String) {
      viewModelScope.launch {
         addImages(listOf(imagePath))
      }
   }

   // IImageEdit owns the technical edit-session rules. If more images are
   // returned than the feature allows, replace() also cleans transient overflow.
   private suspend fun addImages(imagePaths: List<String>) {
      var images = _imageEdit.add(imagePaths)
      if (images.size > MAX_CAR_IMAGE_COUNT) {
         images = _imageEdit.replace(images.take(MAX_CAR_IMAGE_COUNT))
      }

      changeImagePaths(images)
   }

   private fun removeImage(imagePath: String) {
      viewModelScope.launch {
         val images = _imageEdit.remove(imagePath)
         changeImagePaths(images)
      }
   }

   private fun save() {
      if (_isSaving) return

      val state = _stateFlow.value
      val car = state.car ?: return
      val normalized = car.copy(
         manufacturer = car.manufacturer.trim(),
         model = car.model.trim(),
         price = state.priceInput.trim().toIntOrNull(),
      )

      val error = _validator.validateCar(
         normalized,
         state.priceInput,
      )
      if (error != null) {
         _effects.launchShowError(error)
         return
      }

      _stateFlow.update { current: CarUiState ->
         current.copy(car = normalized)
      }
      _isSaving = true

      val job = viewModelScope.launch {
         delay(_timing.delayWrite)

         val result =
            if (_isNew) _carRepository.create(normalized)
            else _carRepository.update(normalized)

         result
            .onSuccess {
               // Only a successful server write commits the image selection.
               _imageEdit.commit()
               normalized.imagePaths
                  .filterNot { imagePath -> imagePath.isRemoteImageUrl() }
                  .forEach { imagePath -> deleteUploadedLocalImageQuietly(imagePath) }
               _isClosing = true
               _effects.showMessage(R.string.message_car_saved,
                        normalized.displayName)
               _effects.emit(CarEffect.NavigateBack(BackReason.Save))
            }
            .onFailure { throwable ->
               val fallback = _stringProvider.getString(R.string.error_car_save)
               _effects.showError(throwable.userMessageOr(fallback, _stringProvider), throwable)
            }


      }
      // Reset the existing save guard even when effect delivery is cancelled.
      job.invokeOnCompletion {
         _isSaving = false
      }
   }

   private fun cancel() {
      _isClosing = true
      viewModelScope.launch {
         _imageEdit.discard()
         _effects.emit(CarEffect.NavigateBack(BackReason.Cancel))
      }
   }



   private suspend fun deleteUploadedLocalImageQuietly(imagePath: String) {
      _imageFileStorage.deleteImageFromAppStorage(imagePath)
         .onFailure { throwable ->
            Alog.e(TAG, "delete uploaded image failed: ${throwable.message}")
         }
   }

   private fun String.isRemoteImageUrl(): Boolean =
      startsWith("http://", ignoreCase = true) ||
         startsWith("https://", ignoreCase = true)

   private companion object {
      const val TAG = "<-CarViewModel"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - userMessageOr(...) aus Shared/UI löst klassifizierte Netzwerkfehler über
 *   IStringProvider auf. Technische Exception-Meldungen werden nicht angezeigt;
 *   andere Fehler behalten den fachlichen Fallback dieses Features.
 * - Das ursprüngliche Throwable bleibt für das Logging im EffectDispatcher erhalten.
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
 *
 * - A5_13 verwendet für Fahrzeugbilder dieselbe Shared-Infrastruktur wie die
 *   vorherigen ImagePicker-Beispiele. Das Feature implementiert keine eigene
 *   Datei- oder Picker-Schicht.
 *
 * - GalleryPickerHandlerMultiple liefert Content-Uris. Erst das ViewModel kopiert diese
 *   über IImageFileStorage in den privaten App-Speicher.
 *
 * - CameraPickerHandler liefert dagegen bereits einen bestätigten internen
 *   Dateipfad. Beide Wege enden anschließend in derselben IImageEdit-Session.
 *
 * - IImageEdit verwaltet Originalbilder, neue Bilder sowie Save/Cancel. Damit
 *   bleibt die technische Lebensdauer der Dateien aus CarViewModel ausgelagert.
 */
