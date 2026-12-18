package de.rogallab.mobile.ui.cars.input_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.usecases.CarUcSave
import de.rogallab.mobile.shared.ui.network.userMessageOr
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import de.rogallab.mobile.ui.common.EditorMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import de.rogallab.mobile.shared.R as SharedR

class CarViewModel(
   carId: String?,
   private val repository: ICarRepository,
   private val personReadModel: IPersonReadModel,
   private val storage: IImageFileStorage,
   private val strings: IStringProvider,
   private val validator: CarValidator,
   effectDelegate: EffectDelegate<CarEffect>,
   private val saveCar: CarUcSave,
   // by leitet effects an den Delegate weiter. Das ViewModel braucht dafür
   // keinen eigenen Code.
) : ViewModel(), IEffectSource<CarEffect> by effectDelegate {

   private val id = carId?.takeUnless(String::isBlank)

   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { CarEffect.ShowError(it) },
      _tag = "<-CarViewModel",
   )

   // Ohne id legt der Editor ein neues Auto an (Create).
   // Mit id ändert er ein vorhandenes Auto (Update).
   private val state = MutableStateFlow(
      CarUiState(
         form = if (id == null) CarForm() else CarForm(id = id),
         isNew = id == null,
      ),
   )
   val stateFlow = state.asStateFlow()

   // Der Entry bleibt bis zum Ende der Exit-Animation bestehen.
   // Der Guard sperrt in dieser Zeit weitere Intents.
   private var isFinished = false

   init {
      readPeople()
      // Nur beim Update lädt der Editor zuerst das Auto vom Server.
      if (id != null) load(id)
   }

   // onIntent ist der einzige Eingang für Aktionen der UI.
   // Jeder erlaubte Intent führt zu einer privaten Funktion oder Änderung.
   fun onIntent(intent: CarIntent) {
      val current = state.value
      if (isFinished || !allows(intent, current)) return
      when (intent) {
         is CarIntent.ManufacturerChanged -> updateForm { it.copy(manufacturer = intent.value) }
         is CarIntent.ModelChanged -> updateForm { it.copy(model = intent.value) }
         is CarIntent.PriceChanged -> updateForm { it.copy(priceInput = intent.value) }
         is CarIntent.SellerChanged -> updateForm { it.copy(personId = intent.personId) }
         is CarIntent.GalleryImagesSelected -> importImages(intent.sourceUris)
         // Der Picker hat die Datei schon gespeichert und geprüft.
         is CarIntent.CameraImageTaken -> addImage(intent.imagePath)
         // Die Datei bleibt liegen. Erst Save ersetzt die Liste auf dem Server.
         is CarIntent.ImageRemoved ->
            updateForm { it.copy(imagePaths = it.imagePaths - intent.imagePath) }
         is CarIntent.ImageFailed -> effectsOut.launchShowError(intent.message)
         CarIntent.RetryLoad -> load(checkNotNull(id))
         CarIntent.RetryPeople -> readPeople()
         CarIntent.Save -> save(current)
         CarIntent.Cancel -> {
            isFinished = true
            effectsOut.launchEmit(CarEffect.Cancelled)
         }
      }
   }

   // Der EditorMode bestimmt, welche Intents erlaubt sind.
   private fun allows(
      intent: CarIntent,
      current: CarUiState,
   ): Boolean = when (intent) {
      CarIntent.Cancel -> current.mode != EditorMode.Saving
      CarIntent.RetryLoad -> current.mode == EditorMode.LoadFailed &&
         current.loadFailure is CarLoadFailure.Failed
      CarIntent.RetryPeople -> current.peopleLoadFailure != null
      is CarIntent.ManufacturerChanged,
      is CarIntent.ModelChanged,
      is CarIntent.PriceChanged,
      is CarIntent.SellerChanged -> current.mode == EditorMode.Ready ||
         current.mode == EditorMode.ImportingImage
      else -> current.mode == EditorMode.Ready
   }

   // load überträgt das gespeicherte Auto in das Formular.
   // Auch Retry verwendet diese Funktion.
   private fun load(id: String) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      state.update { it.copy(mode = EditorMode.Loading, loadFailure = null) }
      viewModelScope.launch {
         repository.findById(id).onSuccess { car ->
            if (car == null) {
               failLoad(CarLoadFailure.NotFound(
                  strings.getString(R.string.error_car_not_found),
               ))
            } else {
               state.update { it.copy(form = car.toCarForm(), mode = EditorMode.Ready) }
            }
         }.onFailure {
            Alog.e("<-CarViewModel", "Failed to load car", it)
            val fallback = strings.getString(R.string.error_car_load)
            failLoad(CarLoadFailure.Failed(it.userMessageOr(fallback, strings)))
         }
      }
   }

   // Die Auswahlliste lädt unabhängig vom Formular.
   private fun readPeople() {
      state.update { it.copy(isPeopleLoading = true, peopleLoadFailure = null) }
      viewModelScope.launch {
         personReadModel.selectSelectItems().onSuccess { items ->
            state.update { it.copy(people = items, isPeopleLoading = false) }
         }.onFailure {
            val fallback = strings.getString(R.string.error_people_load)
            val message = it.userMessageOr(fallback, strings)
            state.update { it.copy(peopleLoadFailure = message, isPeopleLoading = false) }
         }
      }
   }

   // Die Galerie liefert nur Content-URIs auf fremde Bilder.
   // Der Storage kopiert jedes Bild in das private Verzeichnis der App.
   private fun importImages(uris: List<Uri>) {
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.ImportingImage)
      viewModelScope.launch {
         var failure: Throwable? = null
         val free = MAX_CAR_IMAGE_COUNT - state.value.form.imagePaths.size
         uris.take(free).forEach { uri ->
            storage.copyImageToAppStorage(uri)
               .onSuccess(::addImage)
               .onFailure { failure = it }
         }
         // Die übrigen Bilder bleiben erhalten. Es erscheint nur eine Meldung.
         failure?.let {
            // Nach Cancel soll kein Fehler mehr auf der Liste erscheinen.
            if (!isFinished) effectsOut.showError(SharedR.string.error_image_save, it)
         }
         setMode(EditorMode.Ready)
      }
   }

   // Das erste Bild der Liste ist das Hauptbild.
   private fun addImage(path: String) = updateForm { form ->
      if (form.imagePaths.size >= MAX_CAR_IMAGE_COUNT) form
      else form.copy(imagePaths = form.imagePaths + path)
   }

   // Create legt ein neues Auto an. Update ändert das vorhandene.
   private fun save(current: CarUiState) {
      // Eine eigene Kopie der Liste. Der Snapshot für Save ändert sich nicht
      // mehr, auch wenn das Formular später neue Bilder erhält.
      val form = current.form.normalized().copy(imagePaths = current.form.imagePaths.toList())
      updateForm { form }
      validator.validateCar(form)?.let { error ->
         effectsOut.launchShowError(error)
         return
      }
      // Der Write verwendet genau diesen geprüften Snapshot.
      val car = form.toCar()
      // Der Modus wechselt vor launch. Ein zweiter Intent sieht ihn sofort.
      setMode(EditorMode.Saving)

      viewModelScope.launch {
         // Der Use Case lädt neue Bilder hoch und speichert danach das Auto.
      val result = saveCar(car = car, isNew = current.isNew)
         result.onSuccess {
            isFinished = true
            // Der Modus bleibt Saving, bis AppNavigation den Visit schließt.
            effectsOut.emit(CarEffect.Saved(car.displayName))
         }.onFailure {
            setMode(EditorMode.Ready)
            val fallback = strings.getString(R.string.error_car_save)
            effectsOut.showError(it.userMessageOr(fallback, strings), it)
         }
      }
   }

   private fun updateForm(change: (CarForm) -> CarForm) {
      state.update { it.copy(form = change(it.form)) }
   }

   private fun setMode(mode: EditorMode) {
      state.update { it.copy(mode = mode) }
   }

   private fun failLoad(failure: CarLoadFailure) {
      // Modus und Fehler wechseln zusammen. Der Screen sieht keinen
      // Zwischenstand.
      state.update { it.copy(mode = EditorMode.LoadFailed, loadFailure = failure) }
   }
}

/*
 * Didaktik
 * Der Editor folgt demselben Muster wie der Editor der Person. allows prüft den
 * Modus, save schreibt einen geprüften Snapshot, Saved und Cancelled beenden
 * den Visit. Neu sind die Auswahl des Verkäufers und mehrere Bilder.
 *
 * Auto und Personen laden unabhängig voneinander. Scheitert nur die Liste der
 * Personen, bleibt das Formular bedienbar. Deshalb hat die Auswahl im UiState
 * eine eigene Ladeanzeige und einen eigenen Fehler.
 *
 * Das Formular hält eine geordnete Liste aus URLs und lokalen Pfaden. Der
 * Import kopiert neue Bilder nacheinander, so bleibt die Reihenfolge
 * erhalten. Scheitert eines, bleiben die anderen. Der Nutzer sieht nur eine
 * Meldung.
 *
 * Save übergibt die Liste an CarUcSave. Erst dort werden lokale Bilder
 * hochgeladen. Scheitert der Upload, bleibt das Formular mit allen Bildern
 * für einen neuen Versuch erhalten.
 *
 * Lernziele
 * - Sie können ein Muster auf einen Editor mit Auswahlliste übertragen.
 * - Sie können mehrere Bilder importieren und einzelne Fehler abfangen.
 */
