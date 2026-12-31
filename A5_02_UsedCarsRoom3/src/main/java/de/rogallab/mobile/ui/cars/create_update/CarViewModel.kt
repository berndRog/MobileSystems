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
   carId: String?,                                 // null: neues Auto (Create)
   private val _repository: ICarRepository,        // Auto lesen und schreiben (Room)
   private val _personReadModel: IPersonReadModel, // Verkäufer für die Auswahl
   private val _storage: IImageFileStorage,        // Bilder in den App-Speicher kopieren
   private val _strings: IStringProvider,          // Texte aus Ressourcen, ohne Context
   private val _validator: CarValidator,           // dieselben Regeln wie im Screen
   effectDelegate: EffectDelegate<CarEffect>,      // Effects; by reicht sie weiter
   private val _timing: AppTiming,                 // Pausen für Loading/Saving (Tests: 0)
) : ViewModel(), IEffectSource<CarEffect> by effectDelegate {

   private val _id = carId?.takeUnless(String::isBlank)

   // Strings auflösen, Fehler loggen, Effect senden
   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = _strings,
      _errorEffect = { CarEffect.ShowError(it) },
      _tag = "<-CarViewModel",
   )

   private val _stateFlow = MutableStateFlow( // ohne id: Create, mit id: Update
      CarUiState(
         form = if (_id == null) CarForm() else CarForm(id = _id),
         isNew = _id == null,
      ),
   )
   val stateFlow = _stateFlow.asStateFlow()

   private var _isFinished = false // Entry lebt bis Ende der Exit-Animation: Guard sperrt
   private var _peopleObservation: Job? = null

   init {
      observePeople()
      if (_id != null) load(_id) // nur Update lädt zuerst aus Room
   }

   // einziger Eingang: Dispatcher für UI-Aktionen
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
         // Picker hat die Datei schon gespeichert und geprüft
         is CarIntent.CameraImageTaken -> addImage(intent.imagePath)
         is CarIntent.ImageFailed -> _effects.launchShowError(intent.message)
         // Datei bleibt liegen; erst Save ändert die Liste in Room
         is CarIntent.RemoveImage ->
            updateForm { it.copy(imagePaths = it.imagePaths - intent.imagePath) }
         CarIntent.RetryLoad -> load(checkNotNull(_id)) // nur in LoadFailed, also nur beim Update
         CarIntent.RetryPeople -> observePeople()
         CarIntent.Save -> save(current)
         // Cancel schließt ohne Write
         CarIntent.Cancel -> {
            _isFinished = true // erst sperren, dann melden
            _effects.launchEmit(CarEffect.Cancelled)
         }
      }
   }

   // auch für Retry
   private fun load(id: String) {
      // vor launch: zweiter Intent sieht den Modus sofort
      _stateFlow.update { it.copy(mode = CarEditorMode.Loading) }
      viewModelScope.launch {
         delay(_timing.delayRead)
         _repository.findById(id)
            .onSuccess { car ->
               if (car == null) {
                  failLoad(CarLoadFailure.NotFound(
                     _strings.getString(R.string.error_car_not_found),
                  ))
               } else {
                  _stateFlow.update { it.copy(form = car.toCarForm(), mode = CarEditorMode.Ready) }
               }
            }
            .onFailure {
               // Nutzer: Meldung, Log: technischer Grund
               Alog.e("<-CarViewModel", "Failed to load car", it)
               failLoad(CarLoadFailure.Failed(_strings.getString(R.string.error_car_load)))
            }
      }
   }

   // neue Personen ändern nur die Auswahl, nicht das Formular
   private fun observePeople() {
      _peopleObservation?.cancel() // alte Beobachtung beenden
      _stateFlow.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      _peopleObservation = viewModelScope.launch {
         delay(_timing.delayRead)
         _personReadModel.observeSelectItems().collect { result ->
            result
               .onSuccess { items ->
                  _stateFlow.update { it.copy(people = items, isPeopleLoading = false) }
               }
               .onFailure {
                  Alog.e("<-CarViewModel", "Failed to observe people", it)
                  val message = _strings.getString(R.string.error_people_load)
                  _stateFlow.update { it.copy(peopleLoadFailure = message, isPeopleLoading = false) }
               }
         }
      }
   }

   // Galerie liefert nur URIs: jedes Bild in den App-Speicher kopieren
   private fun importImages(uris: List<Uri>) {
      setMode(CarEditorMode.ImportingImage) // vor launch: zweiter Intent sieht den Modus sofort
      viewModelScope.launch {
         var failure: Throwable? = null
         val free = MAX_CAR_IMAGE_COUNT - _stateFlow.value.form.imagePaths.size
         uris.take(free).forEach { uri ->
            _storage.copyImageToAppStorage(uri)
               .onSuccess(::addImage)
               .onFailure { failure = it }
         }
         // übrige Bilder bleiben; nur eine Meldung
         failure?.let {
            // nach Cancel: kein Fehler mehr auf der Liste
            if (!_isFinished) _effects.showError(SharedR.string.error_image_save, it)
         }
         setMode(CarEditorMode.Ready) // auch nach Fehler: Formular bleibt bedienbar
      }
   }

   // erstes Bild = Hauptbild
   private fun addImage(path: String) = updateForm { form ->
      if (form.imagePaths.size >= MAX_CAR_IMAGE_COUNT) form
      else form.copy(imagePaths = form.imagePaths + path)
   }

   // Create oder Update
   private fun save(current: CarUiState) {
      val form = current.form.normalized()
      updateForm { form } // bereinigte Werte sichtbar, auch wenn die Prüfung scheitert
      _validator.validateCar(form)?.let { error ->
         _effects.launchShowError(error) // noch keine Coroutine: launchShowError startet eine
         return
      }
      val car = form.toCar()        // Write mit genau diesem Snapshot
      setMode(CarEditorMode.Saving) // vor launch: zweiter Intent sieht den Modus sofort

      viewModelScope.launch {
         delay(_timing.delayWrite) // Pause macht Saving sichtbar
         val result =
            if (current.isNew) _repository.create(car)
            else _repository.update(car)
         result
            .onSuccess {
               _isFinished = true                              // erst sperren, dann melden
               _effects.emit(CarEffect.Saved(car.displayName)) // bleibt Saving bis der Visit zu ist
            }
            .onFailure {
               setMode(CarEditorMode.Ready) // Eingaben bleiben: korrigieren, erneut speichern
               _effects.showError(R.string.error_car_save, it)
            }
      }
   }

   // update ist atomar: keine Änderung geht verloren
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
