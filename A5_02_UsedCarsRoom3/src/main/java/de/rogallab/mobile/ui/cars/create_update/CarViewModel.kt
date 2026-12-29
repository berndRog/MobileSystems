package de.rogallab.mobile.ui.cars.create_update

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class CarViewModel(
   carId: String?,
   private val _repository: ICarRepository,
   private val _personReadModel: IPersonReadModel,
   private val _storage: IImageFileStorage,
   private val _strings: IStringProvider,
   private val _validator: CarValidator,
   effectDelegate: EffectDelegate<CarEffect>,
   private val _timing: AppTiming,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<CarEffect> by effectDelegate {

   private val _id = carId?.takeUnless(String::isBlank)

   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { CarEffect.ShowError(it) },
      _tag = "<-CarViewModel",
   )

   // Ohne id legt der Editor ein neues Auto an (Create).
   // Mit id ändert er ein vorhandenes Auto (Update).
   private val _stateFlow = MutableStateFlow(
      CarUiState(
         form = if (_id == null) CarForm() else CarForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var _isFinished = false
   private var _peopleObservation: Job? = null

   init {
      observePeople()
      // Nur beim Update lädt der Editor zuerst das Auto aus Room.
      if (_id != null) load(_id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: CarIntent) {
      val current = _stateFlow.value
      if (_isFinished || !current.mode.allows(intent)) return
      if (intent == CarIntent.RetryPeople && current.peopleLoadFailure == null) return
      when (intent) {
         is CarIntent.ManufacturerChange -> updateForm { it.copy(manufacturer = intent.manufacturer) }
         is CarIntent.ModelChange -> updateForm { it.copy(model = intent.model) }
         is CarIntent.PriceChange -> updateForm { it.copy(priceInput = intent.price) }
         is CarIntent.SellerChange -> updateForm { it.copy(personId = intent.personId) }
         is CarIntent.GalleryImagesSelected -> importImages(intent.sourceUris)
         // Der Picker hat die Datei schon gespeichert und geprüft.
         is CarIntent.CameraImageTaken -> addImage(intent.imagePath)
         is CarIntent.ImageFailed -> _effects.launchShowError(intent.message)
         // Die Datei bleibt liegen. Erst Save ändert die Liste in Room.
         is CarIntent.RemoveImage ->
            updateForm { it.copy(imagePaths = it.imagePaths - intent.imagePath) }
         CarIntent.RetryLoad -> load(checkNotNull(_id))
         CarIntent.RetryPeople -> observePeople()
         CarIntent.Save -> save(current)
         CarIntent.Cancel -> {
            _isFinished = true
            _effects.launchEmit(CarEffect.Cancelled)
         }
      }
   }

   // load überträgt das gespeicherte Auto in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      _stateFlow.update { it.copy(mode = CarEditorMode.Loading) }
      viewModelScope.launch {
         delay(_timing.delayRead)
         _repository.findById(id).onSuccess { car ->
            if (car == null) {
               failLoad(CarLoadFailure.NotFound(
                  _strings.getString(R.string.error_car_not_found),
               ))
            } else {
               _stateFlow.update { it.copy(form = car.toCarForm(), mode = CarEditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-CarViewModel", "Failed to load car", it)
            failLoad(CarLoadFailure.Failed(_strings.getString(R.string.error_car_load)))
         }
      }
   }

   // Neue Personen aus Room ändern nur die Auswahl, nicht das Formular.
   private fun observePeople() {
      // Retry beendet zuerst die alte Beobachtung.
      _peopleObservation?.cancel()
      _stateFlow.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      _peopleObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _personReadModel.observeSelectItems().collect { result ->
            result.onSuccess { items ->
               _stateFlow.update { it.copy(people = items, isPeopleLoading = false) }
            }.onFailure {
               Alog.e("<-CarViewModel", "Failed to observe people", it)
               val message = _strings.getString(R.string.error_people_load)
               _stateFlow.update { it.copy(peopleLoadFailure = message, isPeopleLoading = false) }
            }
         }
      }
   }

   // Die Galerie liefert nur Content-URIs auf fremde Bilder.
   // Der Storage kopiert jedes Bild in das private Verzeichnis der App.
   private fun importImages(uris: List<Uri>) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(CarEditorMode.ImportingImage)
      viewModelScope.launch {
         var failure: Throwable? = null
         val free = MAX_CAR_IMAGE_COUNT - _stateFlow.value.form.imagePaths.size
         uris.take(free).forEach { uri ->
            _storage.copyImageToAppStorage(uri)
               .onSuccess(::addImage)
               .onFailure { failure = it }
         }
         // Die übrigen Bilder bleiben erhalten. Es erscheint nur eine Meldung.
         failure?.let {
            // Nach Cancel soll kein Fehler mehr auf der Liste erscheinen.
            if (!_isFinished) _effects.showError(SharedR.string.error_image_save, it)
         }
         setMode(CarEditorMode.Ready)
      }
   }

   // Das erste Bild der Liste ist das Hauptbild.
   private fun addImage(path: String) = updateForm { form ->
      if (form.imagePaths.size >= MAX_CAR_IMAGE_COUNT) form
      else form.copy(imagePaths = form.imagePaths + path)
   }

   // Create legt ein neues Auto an. Update ändert das vorhandene.
   private fun save(current: CarUiState) {
      val form = current.form.normalized()
      updateForm { form }
      _validator.validateCar(form)?.let { error ->
         _effects.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val car = form.toCar()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(CarEditorMode.Saving)

      viewModelScope.launch {
         delay(_timing.delayWrite)
         val result = if (current.isNew) _repository.create(car)
            else _repository.update(car)
         result.onSuccess {
            _isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            _effects.emit(CarEffect.Saved(car.displayName))
         }.onFailure {
            setMode(CarEditorMode.Ready)
            _effects.showError(R.string.error_car_save, it)
         }
      }
   }

   private fun updateForm(change: (CarForm) -> CarForm) {
      _stateFlow.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: CarEditorMode) {
      _stateFlow.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: CarLoadFailure) {
      _stateFlow.update { it.copy(mode = CarEditorMode.LoadFailed(failure)) }
   }
}

/*
 * Didaktik
 * Der Editor folgt dem Muster des Personen-Editors. Der Modus prüft die
 * Intents mit allows. save schreibt einen geprüften Snapshot. Saved und
 * Cancelled beenden den Visit. Neu sind die Auswahl des Verkäufers und
 * mehrere Bilder.
 *
 * Auto und Personen laden unabhängig voneinander. Scheitert nur die Liste der
 * Personen, bleibt das Formular bedienbar. Deshalb hat die Auswahl im UiState
 * eine eigene Ladeanzeige und einen eigenen Fehler.
 *
 * Das Formular hält eine geordnete Liste von Bildpfaden. Der Import kopiert die
 * Bilder nacheinander, so bleibt die Reihenfolge erhalten. Scheitert eines,
 * bleiben die anderen. Der Nutzer sieht nur eine Meldung.
 *
 * Lernziele
 * - Sie können ein Muster auf einen Editor mit Auswahlliste übertragen.
 * - Sie können mehrere Bilder importieren und einzelne Fehler abfangen.
 */
