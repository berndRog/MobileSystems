package de.rogallab.mobile.ui.camerax

import android.annotation.SuppressLint
import android.app.Application
import androidx.annotation.StringRes
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileDescriptorOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.usecases.PhotoUcSave
import de.rogallab.mobile.domain.usecases.VideoUcFinish
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =====================================================================================
// CameraViewModel – Überblick
//
//   1. Setup       State und Scope für abschließende Arbeiten einrichten.
//   2. CameraX     Use Cases: Preview, ImageCapture, VideoCapture
//   3. Lifecycle   Kamera an den Screen binden und wieder freigeben.
//   4. Intents     Zentraler Einstiegspunkt für alle Benutzeraktionen
//   5. Photo       In eine private Datei aufnehmen, danach PhotoUcSave.
//   6. Video       Direkt in MediaStore aufnehmen, danach VideoUcFinish
//   7. Effects     Einmalige Meldungen an die UI senden.
//   8. Cleanup     onCleared() und Hilfsfunktionen
//
// Android Studio: Ctrl+Shift+Minus (macOS: Cmd+Shift+Minus) collapses all regions,
// Ctrl+Shift+Plus klappt sie wieder auf.
// =====================================================================================
class CameraViewModel(
   application: Application,
   // data sources (Shared)
   private val _imageFileStorage: IImageFileStorage,
   private val _videoMediaStore: IVideoMediaStore,
   // use cases (domain)
   private val _photoUcSave: PhotoUcSave,
   private val _videoUcFinish: VideoUcFinish,
   // UI-Unterstützung: Texte und einmalige Effects
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<CameraEffect>,
) : AndroidViewModel(application),
   IEffectSource<CameraEffect> by _effectDelegate {

   //region 1. Setup – state and scopes ---------------------------------------------

   // State: die einzige persistente Ausgabe dieses ViewModel
   private val _stateFlow = MutableStateFlow(CameraUiState())
   val stateFlow: StateFlow<CameraUiState> = _stateFlow.asStateFlow()

   // Zwei Scopes mit unterschiedlichen Aufgaben:
   //   viewModelScope -> Vorbereitung; wird zusammen mit dem ViewModel abgebrochen.
   //   finishScope    -> Abschlussarbeiten; müssen auch nach onCleared() enden,
   //                     sonst bleibt ein verborgenes Video oder eine private Datei zurück.
   private val finishScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

   //endregion

   //region 2. CameraX – use cases --------------------------------------------------

   // Preview (Viewfinder) veröffentlicht seine SurfaceRequest als Teil des UI-State.
   private val preview = Preview.Builder().build().apply {
      setSurfaceProvider { request ->
         _stateFlow.update { it.copy(surfaceRequest = request) }
      }
   }

   // ImageCapture (photo)
   private val imageCapture = ImageCapture.Builder().build()

   // VideoCapture (video): Der Recorder wählt HD oder die nächstmögliche Qualität.
   private val recorder = Recorder.Builder()
      .setQualitySelector(
         QualitySelector.from(
            Quality.HD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)
         )
      )
      .build()

   private val videoCapture = VideoCapture.withOutput(recorder)

   //endregion

   //region 3. Lifecycle – bind the camera to the screen ----------------------------

   // Ausnahme von der Intent-Regel: Diese suspend-Funktion ist an den Lifecycle
   // der Komposition gebunden, nicht an eine Benutzeraktion. Sie wartet bis zum Abbruch des Aufrufers.
   //
   //   awaitInstance -> unbindAll -> bindToLifecycle -> awaitCancellation
   //                                                    ... screen is left ...
   //                                                 -> finally: unbindAll
   suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
      val provider = ProcessCameraProvider.awaitInstance(getApplication())
      provider.unbindAll()
      provider.bindToLifecycle(
         lifecycleOwner,
         CameraSelector.DEFAULT_BACK_CAMERA,
         preview, imageCapture, videoCapture
      )
      try {
         awaitCancellation()
      } finally {
         // Beim Verlassen des Screens wird die Kamera freigegeben.
         provider.unbindAll()
      }
   }

   //endregion

   //region 4. Intents – entry point for user actions -------------------------------

   // Dispatcher: einziger öffentlicher Einstieg für alle Ereignisse aus der UI-Schicht.
   fun onIntent(intent: CameraIntent) {
      when (intent) {
         CameraIntent.TakePhoto -> takePhoto()
         is CameraIntent.ToggleRecording -> toggleRecording(intent.audioGranted)
      }
   }

   //endregion

   //region 5. Photo – private file, then PhotoUcSave -------------------------------
   //
   //   takePhoto()     1. empty private JPEG file      (viewModelScope)
   //                   2. CameraX schreibt in die Datei.
   //   finishPhoto()   3. verify, export, delete       (finishScope)

   private fun takePhoto() {
      val app = getApplication<Application>()

      viewModelScope.launch {
         // 1. Eine leere private JPEG-Datei als Aufnahmeziel anlegen.
         val imagePath = _imageFileStorage.createPrivateImageFile()
            .getOrElse { throwable ->
               Alog.e(TAG, "createPrivateImageFile failed: ${throwable.message}")
               emitError(R.string.camera_photo_failed)
               return@launch
            }

         // 2. CameraX schreibt das JPEG direkt in die private Datei.
         val output = ImageCapture.OutputFileOptions.Builder(File(imagePath)).build()

         try {
            imageCapture.takePicture(
               output,
               ContextCompat.getMainExecutor(app),
               object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                     finishScope.launch { finishPhoto(imagePath) }
                  }

                  override fun onError(e: ImageCaptureException) {
                     Alog.e(TAG, "takePhoto failed: ${e.message}")
                     finishScope.launch {
                        // Die leere private Datei der fehlgeschlagenen Aufnahme entfernen.
                        _imageFileStorage.deleteImageFromAppStorage(imagePath)
                        emitError(R.string.camera_photo_failed)
                     }
                  }
               }
            )
         } catch (e: Exception) {
            // takePicture konnte nicht starten: Die private Datei verwerfen.
            Alog.e(TAG, "takePicture failed to start: ${e.message}")
            _imageFileStorage.deleteImageFromAppStorage(imagePath)
            emitError(R.string.camera_photo_failed)
         }
      }
   }

   // 3. Private Datei prüfen, in die Galerie exportieren und die private Kopie entfernen.
   private suspend fun finishPhoto(imagePath: String) {
      _photoUcSave(imagePath, ALBUM, "IMG_${timestamp()}")
         .onSuccess { emitMessage(R.string.camera_photo_saved) }
         .onFailure {
            Alog.e(TAG, "save photo failed: ${it.message}")
            emitError(R.string.camera_photo_failed)
         }
   }

   //endregion

   //region 6. Video – MediaStore entry, then VideoUcFinish -------------------------
   //
   //   toggleRecording()  running? -> stop()                      (Finalize follows)
   //                      1. hidden MediaStore entry (IS_PENDING)  (viewModelScope)
   //                      2. Der Recorder schreibt in dessen Descriptor
   //   finishVideo()      3. Veröffentlichen oder verwerfen       (finishScope)

   private var activeRecording: Recording? = null  // != null während der Aufnahme
   private var pendingVideo: PendingVideo? = null  // Verborgener Eintrag der Aufnahme
   private var isPreparingVideo = false            // Schützt vor Doppelklicks

   // Der Aufrufer prüft RECORD_AUDIO; ohne diese Berechtigung wird ohne Ton aufgenommen.
   @SuppressLint("MissingPermission")
   private fun toggleRecording(audioGranted: Boolean) {
      // Eine Aufnahme läuft: Stoppen; das Finalize-Event beendet sie.
      val running = activeRecording
      if (running != null) {
         running.stop()
         return
      }
      if (isPreparingVideo) return
      isPreparingVideo = true

      viewModelScope.launch {
         val app = getApplication<Application>()

         // 1. Verborgener MediaStore-Eintrag mit schreibbarem Descriptor.
         val pending = _videoMediaStore
            .createPendingVideo(groupName = ALBUM, fileName = "VID_${timestamp()}")
            .getOrElse {
               Alog.e(TAG, "createPendingVideo failed: ${it.message}")
               emitError(R.string.camera_video_failed)
               isPreparingVideo = false
               return@launch
            }
         pendingVideo = pending

         // 2. Der Recorder schreibt direkt in den Descriptor.
         try {
            val output = FileDescriptorOutputOptions.Builder(pending.fileDescriptor).build()
            var prepared = recorder.prepareRecording(app, output)
            if (audioGranted) prepared = prepared.withAudioEnabled()

            activeRecording = prepared.start(ContextCompat.getMainExecutor(app)) { event ->
               when (event) {
                  is VideoRecordEvent.Start ->
                     _stateFlow.update { it.copy(isRecording = true) }

                  is VideoRecordEvent.Finalize -> {
                     activeRecording = null
                     _stateFlow.update { it.copy(isRecording = false) }
                     val finished = pendingVideo
                     pendingVideo = null
                     finishScope.launch { finishVideo(finished, event) }
                  }

                  else -> Unit
               }
            }
         } catch (e: Exception) {
            // Aufnahme konnte nicht starten: Den verborgenen Eintrag verwerfen.
            Alog.e(TAG, "start recording failed: ${e.message}")
            pendingVideo = null
            pending.close()
            _videoMediaStore.deleteVideoFromMediaStore(pending.uri)
            emitError(R.string.camera_video_failed)
         } finally {
            isPreparingVideo = false
         }
      }
   }

   // 3. Ein abgeschlossenes Video veröffentlichen oder ein fehlgeschlagenes verwerfen.
   private suspend fun finishVideo(
      pending: PendingVideo?,
      event: VideoRecordEvent.Finalize,
   ) {
      if (pending == null) return
      if (event.hasError()) Alog.e(TAG, "recording failed, error code ${event.error}")

      _videoUcFinish(pending, recordedSuccessfully = !event.hasError())
         .onSuccess { uri ->
            Alog.v(TAG, "video published, lastVideoUri = $uri")
            // Das veröffentlichte Video merken, damit der Viewer es direkt öffnen kann.
            _stateFlow.update { it.copy(lastVideoUri = uri) }
            emitMessage(R.string.camera_video_saved)
         }
         .onFailure { emitError(R.string.camera_video_failed) }
   }

   //endregion

   //region 7. Effects – one-time messages to the UI --------------------------------

   // Text mit IStringProvider aufbauen und als einmaligen Effect senden.
   private suspend fun emitMessage(@StringRes resId: Int) = _effectDelegate.emit(
      CameraEffect.ShowMessage(_stringProvider.getString(resId))
   )

   private suspend fun emitError(@StringRes resId: Int) = _effectDelegate.emit(
      CameraEffect.ShowError(_stringProvider.getString(resId))
   )

   //endregion

   //region 8. Cleanup and helpers --------------------------------------------------

   override fun onCleared() {
      activeRecording?.stop()           // Finalize läuft weiter und veröffentlicht das Video.
      super.onCleared()
   }

   private fun timestamp(): String =
      SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
         .format(System.currentTimeMillis())

   companion object {
      private const val TAG = "<-CameraViewModel"
      private const val ALBUM = "A4_02_CameraX"
   }

   //endregion
}

/*
 * Didaktik / Lernziele:
 *
 * - Gliederung: Das ViewModel ist in acht Abschnitte (Regions) geteilt. In
 *   Android Studio lassen sich alle Regions zuklappen, dann bleibt nur die
 *   Gliederung sichtbar. Von dort aus kann man Abschnitt für Abschnitt
 *   "hineinzoomen".
 *
 * - Das CameraViewModel folgt dem Muster der übrigen ViewModels: Die UI sendet
 *   Intents über onIntent(), das ViewModel veröffentlicht seinen Zustand als
 *   StateFlow<CameraUiState> und einmalige Meldungen als Effects. Jede
 *   Information hat genau einen Weg:
 *
 *      UI -> ViewModel               CameraIntent (TakePhoto, ToggleRecording)
 *      ViewModel -> UI, dauerhaft    CameraUiState (surfaceRequest, isRecording,
 *                                                   lastVideoUri)
 *      ViewModel -> UI, einmalig     CameraEffect (ShowMessage, ShowError)
 *
 * - Entscheidungsfrage State oder Effect: Soll die Information nach einer Drehung
 *   des Geräts noch vorhanden sein? Dann ist sie State. lastVideoUri ist State,
 *   weil der Viewer-Screen die URI auch später noch braucht. "Video gespeichert"
 *   ist ein Effect, weil es nur ein Ereignis ist.
 *
 * - bindToCamera() ist die bewusste Ausnahme vom Intent-Prinzip. Die Funktion ist
 *   keine Nutzeraktion, sondern eine suspendierende Operation, die an den
 *   Lebenszyklus der Composition gebunden ist. Sie wartet mit awaitCancellation()
 *   und gibt die Kamera im finally-Block frei, sobald der Screen verlassen wird.
 *
 * - CameraX bindet drei Use Cases an einen LifecycleOwner:
 *   Preview (Sucher), ImageCapture (Foto) und VideoCapture (Video). Der
 *   SurfaceRequest der Preview wird als State veröffentlicht, die UI zeichnet ihn
 *   mit dem CameraXViewfinder.
 *
 * - Das Foto wird in zwei Stufen gespeichert. CameraX schreibt zuerst in eine
 *   private Datei (IImageFileStorage). Erst danach prüft PhotoUcSave die Datei und
 *   exportiert sie in den MediaStore (IImageMediaStore). Ein fehlgeschlagener
 *   Versuch hinterlässt kein halbes Bild in der Galerie.
 *
 * - Das Video wird dagegen direkt in den MediaStore geschrieben, weil Videos groß
 *   sind. Eine Kopie aus dem privaten Speicher würde den Platzbedarf verdoppeln.
 *   IVideoMediaStore legt zuerst einen unsichtbaren Eintrag (IS_PENDING) an. Der
 *   Recorder schreibt in dessen FileDescriptor. VideoUcFinish veröffentlicht den
 *   Eintrag oder verwirft ihn.
 *
 * - Warum UseCases? PhotoUcSave und VideoUcFinish verbinden mehrere Datenquellen
 *   bzw. treffen eine Entscheidung nach dem Ergebnis der Aufnahme und räumen im
 *   Fehlerfall auf. Das ist fachliche Logik. Einzelne Aufrufe wie
 *   createPendingVideo() oder createPrivateImageFile() greift das ViewModel direkt
 *   auf die Schnittstelle zu, dafür ist kein UseCase nötig. CameraX selbst bleibt
 *   im ViewModel, weil es an Lebenszyklus und UI gebunden ist.
 *
 * - Zwei Scopes mit unterschiedlicher Aufgabe:
 *   viewModelScope  -> Vorbereitung, wird mit dem ViewModel abgebrochen
 *   finishScope     -> Abschluss, muss auch nach onCleared() fertig werden,
 *                      sonst bleibt ein halbes Video oder eine private Datei zurück.
 *   Faustregel: Arbeit, die einen konsistenten Zustand herstellt, gehört nicht in
 *   einen Scope, der jederzeit abgebrochen werden kann. Der SupervisorJob sorgt
 *   dafür, dass ein Fehler spätere Abschlussarbeiten nicht beeinträchtigt.
 *
 * - Callbacks und Coroutines: CameraX meldet Ergebnisse über Callbacks
 *   (OnImageSavedCallback, VideoRecordEvent). emit() ist eine suspend-Funktion.
 *   Die Brücke ist launch { ... } im passenden Scope.
 *
 * - Das Ende einer Aufnahme wird nicht beim Klick, sondern erst beim
 *   VideoRecordEvent.Finalize gemeldet. Erst dann ist die Datei vollständig.
 *   isPreparingVideo schützt vor doppeltem Klicken, solange die Aufnahme noch
 *   vorbereitet wird.
 *
 * - RECORD_AUDIO ist optional. Der Aufrufer prüft die Berechtigung und übergibt
 *   nur das Ergebnis (audioGranted). Das ViewModel kennt Manifest.permission nicht
 *   und ist dadurch ohne Gerät testbar. withAudioEnabled() ohne Berechtigung würde
 *   eine SecurityException auslösen, deshalb @SuppressLint("MissingPermission")
 *   mit Kommentar.
 *
 * - Texte entstehen im ViewModel über IStringProvider. Der Effect trägt den
 *   fertigen String, die UI braucht keinen Context und keine Ressourcen.
 *
 * - AndroidViewModel wird hier bewusst vereinfachend verwendet, weil CameraX den
 *   Application-Context braucht. Sauberer wäre ein Interface ICameraController in
 *   der Domain-Ebene mit einer Implementierung in der Data-Ebene (Übung).
 *
 * Lernziele:
 *
 * - Intent, State und Effect als getrennte Kommunikationswege unterscheiden.
 * - CameraX-Use-Cases an den Lebenszyklus binden und Ressourcen freigeben.
 * - Zweistufiges Speichern mit privater Datei bzw. IS_PENDING verstehen.
 * - Entscheiden, wann ein UseCase sinnvoll ist und wann nicht.
 * - Scopes nach ihrer Aufgabe wählen (viewModelScope und finishScope).
 * - Callback-APIs mit Coroutinen verbinden.
 * - Berechtigungsergebnisse als einfache Daten ins ViewModel geben.
 */



/*
package de.rogallab.mobile.ui.camerax

import android.annotation.SuppressLint
import android.app.Application
import androidx.annotation.StringRes
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileDescriptorOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.usecases.PhotoUcSave
import de.rogallab.mobile.domain.usecases.VideoUcFinish
import de.rogallab.mobile.shared.domain.IEffectSource
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CameraViewModel(
   application: Application,
   private val _imageFileStorage: IImageFileStorage,
   private val _videoMediaStore: IVideoMediaStore,
   private val _photoUcSave: PhotoUcSave,
   private val _videoUcFinish: VideoUcFinish,
   private val _stringProvider: IStringProvider,
   private val _effectDelegate: EffectDelegate<CameraEffect>,
) : AndroidViewModel(application),
   IEffectSource<CameraEffect> by _effectDelegate {

   // State: die einzige persistente Ausgabe dieses ViewModel
   private val _stateFlow = MutableStateFlow(CameraUiState())
   val stateFlow: StateFlow<CameraUiState> = _stateFlow.asStateFlow()

   // Scope über die ViewModel-Lebensdauer hinaus: Eine in onCleared() gestoppte Aufnahme endet
   // asynchron; Foto oder Video müssen dennoch veröffentlicht oder verworfen werden.
   private val finishScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

   // ---------------------------------------------------------------- CameraX

   // Preview veröffentlicht seine SurfaceRequest als Teil des UI-State.
   private val preview = Preview.Builder().build().apply {
      setSurfaceProvider { request ->
         _stateFlow.update { it.copy(surfaceRequest = request) }
      }
   }

   private val imageCapture = ImageCapture.Builder().build()

   private val recorder = Recorder.Builder()
      .setQualitySelector(
         QualitySelector.from(
            Quality.HD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)
         )
      )
      .build()

   private val videoCapture = VideoCapture.withOutput(recorder)

   private var activeRecording: Recording? = null
   private var pendingVideo: PendingVideo? = null
   private var isPreparingVideo = false            // guards against double clicks

   // Dispatcher: einziger öffentlicher Einstieg für alle Ereignisse aus der UI-Schicht.
   fun onIntent(intent: CameraIntent) {
      when (intent) {
         CameraIntent.TakePhoto -> takePhoto()
         is CameraIntent.ToggleRecording -> toggleRecording(intent.audioGranted)
      }
   }

   // Ausnahme von der Intent-Regel: Diese suspend-Funktion ist an den Lifecycle
   // der Komposition gebunden, nicht an eine Benutzeraktion. Sie wartet bis zum Abbruch des Aufrufers.
   suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
      val provider = ProcessCameraProvider.awaitInstance(getApplication())
      provider.unbindAll()
      provider.bindToLifecycle(
         lifecycleOwner,
         CameraSelector.DEFAULT_BACK_CAMERA,
         preview, imageCapture, videoCapture
      )
      try {
         awaitCancellation()
      } finally {
         // Beim Verlassen des Screens wird die Kamera freigegeben.
         provider.unbindAll()
      }
   }

   // ---------------------------------------------------------------- Foto

   private fun takePhoto() {
      val app = getApplication<Application>()

      viewModelScope.launch {
         // 1. Eine leere private JPEG-Datei als Aufnahmeziel anlegen.
         val imagePath = _imageFileStorage.createPrivateImageFile()
            .getOrElse { throwable ->
               Alog.e(TAG, "createCameraImageFile failed: ${throwable.message}")
               emitError(R.string.camera_photo_failed)
               return@launch
            }

         // 2. CameraX schreibt das JPEG direkt in die private Datei.
         val output = ImageCapture.OutputFileOptions.Builder(File(imagePath)).build()

         try {
            imageCapture.takePicture(
               output,
               ContextCompat.getMainExecutor(app),
               object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                     finishScope.launch { finishPhoto(imagePath) }
                  }

                  override fun onError(e: ImageCaptureException) {
                     Alog.e(TAG, "takePhoto failed: ${e.message}")
                     finishScope.launch {
                        // Die leere private Datei der fehlgeschlagenen Aufnahme entfernen.
                        _imageFileStorage.deleteImageFromAppStorage(imagePath)
                        emitError(R.string.camera_photo_failed)
                     }
                  }
               }
            )
         } catch (e: Exception) {
            // takePicture konnte nicht starten: Die private Datei verwerfen.
            Alog.e(TAG, "takePicture failed to start: ${e.message}")
            _imageFileStorage.deleteImageFromAppStorage(imagePath)
            emitError(R.string.camera_photo_failed)
         }
      }
   }

   // 3. Private Datei prüfen, in die Galerie exportieren und die private Kopie entfernen.
   private suspend fun finishPhoto(imagePath: String) {
      _photoUcSave(imagePath, ALBUM, "IMG_${timestamp()}")
         .onSuccess { emitMessage(R.string.camera_photo_saved) }
         .onFailure {
            Alog.e(TAG, "save photo failed: ${it.message}")
            emitError(R.string.camera_photo_failed)
         }
   }

   // ---------------------------------------------------------------- Video

   // Der Aufrufer prüft RECORD_AUDIO; ohne diese Berechtigung wird ohne Ton aufgenommen.
   @SuppressLint("MissingPermission")
   private fun toggleRecording(audioGranted: Boolean) {
      val running = activeRecording
      if (running != null) {
         running.stop()                  // Das Finalize-Ereignis beendet die Aufnahme
         return
      }
      if (isPreparingVideo) return
      isPreparingVideo = true

      viewModelScope.launch {
         val app = getApplication<Application>()

         // 1. Verborgener MediaStore-Eintrag mit schreibbarem Descriptor.
         val pending = _videoMediaStore
            .createPendingVideo(groupName = ALBUM, fileName = "VID_${timestamp()}")
            .getOrElse {
               Alog.e(TAG, "createPendingVideo failed: ${it.message}")
               emitError(R.string.camera_video_failed)
               isPreparingVideo = false
               return@launch
            }
         pendingVideo = pending

         // 2. Der Recorder schreibt direkt in den Descriptor.
         try {
            val output = FileDescriptorOutputOptions.Builder(pending.fileDescriptor).build()
            var prepared = recorder.prepareRecording(app, output)
            if (audioGranted) prepared = prepared.withAudioEnabled()

            activeRecording = prepared.start(ContextCompat.getMainExecutor(app)) { event ->
               when (event) {
                  is VideoRecordEvent.Start ->
                     _stateFlow.update { it.copy(isRecording = true) }

                  is VideoRecordEvent.Finalize -> {
                     activeRecording = null
                     _stateFlow.update { it.copy(isRecording = false) }
                     val finished = pendingVideo
                     pendingVideo = null
                     finishScope.launch { finishVideo(finished, event) }
                  }

                  else -> Unit
               }
            }
         } catch (e: Exception) {
            // Aufnahme konnte nicht starten: Den verborgenen Eintrag verwerfen.
            Alog.e(TAG, "start recording failed: ${e.message}")
            pendingVideo = null
            pending.close()
            _videoMediaStore.deleteVideoFromMediaStore(pending.uri)
            emitError(R.string.camera_video_failed)
         } finally {
            isPreparingVideo = false
         }
      }
   }

   // 3. Ein abgeschlossenes Video veröffentlichen oder ein fehlgeschlagenes verwerfen.
   private suspend fun finishVideo(
      pending: PendingVideo?,
      event: VideoRecordEvent.Finalize,
   ) {
      if (pending == null) return
      if (event.hasError()) Alog.e(TAG, "recording failed, error code ${event.error}")

      _videoUcFinish(pending, recordedSuccessfully = !event.hasError())
         .onSuccess { uri ->
            Alog.v(TAG, "video published, lastVideoUri = $uri")
            // Das veröffentlichte Video merken, damit der Viewer es direkt öffnen kann.
            _stateFlow.update { it.copy(lastVideoUri = uri) }
            emitMessage(R.string.camera_video_saved)
         }
         .onFailure { emitError(R.string.camera_video_failed) }
   }

   // ---------------------------------------------------------------- Effects

   // Text mit IStringProvider aufbauen und als einmaligen Effect senden.
   private suspend fun emitMessage(@StringRes resId: Int) = _effectDelegate.emit(
      CameraEffect.ShowMessage(_stringProvider.getString(resId))
   )

   private suspend fun emitError(@StringRes resId: Int) = _effectDelegate.emit(
      CameraEffect.ShowError(_stringProvider.getString(resId))
   )

   override fun onCleared() {
      activeRecording?.stop()           // Finalize läuft weiter und veröffentlicht das Video.
      super.onCleared()
   }

   private fun timestamp(): String =
      SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
         .format(System.currentTimeMillis())

   companion object {
      private const val TAG = "<-CameraViewModel"
      private const val ALBUM = "A4_02_CameraX"
   }
}

*/
/*
 * Didaktik / Lernziele:
 *
 * - Das CameraViewModel folgt dem Muster der übrigen ViewModels: Die UI sendet
 *   Intents über onIntent(), das ViewModel veröffentlicht seinen Zustand als
 *   StateFlow<CameraUiState> und einmalige Meldungen als Effects. Jede
 *   Information hat genau einen Weg:
 *
 *      UI -> ViewModel               CameraIntent (TakePhoto, ToggleRecording)
 *      ViewModel -> UI, dauerhaft    CameraUiState (surfaceRequest, isRecording,
 *                                                   lastVideoUri)
 *      ViewModel -> UI, einmalig     CameraEffect (ShowMessage, ShowError)
 *
 * - Entscheidungsfrage State oder Effect: Soll die Information nach einer Drehung
 *   des Geräts noch vorhanden sein? Dann ist sie State. lastVideoUri ist State,
 *   weil der Viewer-Screen die URI auch später noch braucht. "Video gespeichert"
 *   ist ein Effect, weil es nur ein Ereignis ist.
 *
 * - bindToCamera() ist die bewusste Ausnahme vom Intent-Prinzip. Die Funktion ist
 *   keine Nutzeraktion, sondern eine suspendierende Operation, die an den
 *   Lebenszyklus der Composition gebunden ist. Sie wartet mit awaitCancellation()
 *   und gibt die Kamera im finally-Block frei, sobald der Screen verlassen wird.
 *
 * - CameraX bindet drei Use Cases an einen LifecycleOwner:
 *   Preview (Sucher), ImageCapture (Foto) und VideoCapture (Video). Der
 *   SurfaceRequest der Preview wird als State veröffentlicht, die UI zeichnet ihn
 *   mit dem CameraXViewfinder.
 *
 * - Das Foto wird in zwei Stufen gespeichert. CameraX schreibt zuerst in eine
 *   private Datei (IImageFileStorage). Erst danach prüft PhotoUcSave die Datei und
 *   exportiert sie in den MediaStore (IImageMediaStore). Ein fehlgeschlagener
 *   Versuch hinterlässt kein halbes Bild in der Galerie.
 *
 * - Das Video wird dagegen direkt in den MediaStore geschrieben, weil Videos groß
 *   sind. Eine Kopie aus dem privaten Speicher würde den Platzbedarf verdoppeln.
 *   IVideoMediaStore legt zuerst einen unsichtbaren Eintrag (IS_PENDING) an. Der
 *   Recorder schreibt in dessen FileDescriptor. VideoUcFinish veröffentlicht den
 *   Eintrag oder verwirft ihn.
 *
 * - Warum UseCases? PhotoUcSave und VideoUcFinish verbinden mehrere Datenquellen
 *   bzw. treffen eine Entscheidung nach dem Ergebnis der Aufnahme und räumen im
 *   Fehlerfall auf. Das ist fachliche Logik. Einzelne Aufrufe wie
 *   createPendingVideo() oder createCameraImageFile() greift das ViewModel direkt
 *   auf die Schnittstelle zu, dafür ist kein UseCase nötig. CameraX selbst bleibt
 *   im ViewModel, weil es an Lebenszyklus und UI gebunden ist.
 *
 * - Zwei Scopes mit unterschiedlicher Aufgabe:
 *   viewModelScope  -> Vorbereitung, wird mit dem ViewModel abgebrochen
 *   finishScope     -> Abschluss, muss auch nach onCleared() fertig werden,
 *                      sonst bleibt ein halbes Video oder eine private Datei zurück.
 *   Faustregel: Arbeit, die einen konsistenten Zustand herstellt, gehört nicht in
 *   einen Scope, der jederzeit abgebrochen werden kann. Der SupervisorJob sorgt
 *   dafür, dass ein Fehler spätere Abschlussarbeiten nicht beeinträchtigt.
 *
 * - Callbacks und Coroutines: CameraX meldet Ergebnisse über Callbacks
 *   (OnImageSavedCallback, VideoRecordEvent). emit() ist eine suspend-Funktion.
 *   Die Brücke ist launch { ... } im passenden Scope.
 *
 * - Das Ende einer Aufnahme wird nicht beim Klick, sondern erst beim
 *   VideoRecordEvent.Finalize gemeldet. Erst dann ist die Datei vollständig.
 *   isPreparingVideo schützt vor doppeltem Klicken, solange die Aufnahme noch
 *   vorbereitet wird.
 *
 * - RECORD_AUDIO ist optional. Der Aufrufer prüft die Berechtigung und übergibt
 *   nur das Ergebnis (audioGranted). Das ViewModel kennt Manifest.permission nicht
 *   und ist dadurch ohne Gerät testbar. withAudioEnabled() ohne Berechtigung würde
 *   eine SecurityException auslösen, deshalb @SuppressLint("MissingPermission")
 *   mit Kommentar.
 *
 * - Texte entstehen im ViewModel über IStringProvider. Der Effect trägt den
 *   fertigen String, die UI braucht keinen Context und keine Ressourcen.
 *
 * - AndroidViewModel wird hier bewusst vereinfachend verwendet, weil CameraX den
 *   Application-Context braucht. Sauberer wäre ein Interface ICameraController in
 *   der Domain-Ebene mit einer Implementierung in der Data-Ebene (Übung).
 *
 * Lernziele:
 *
 * - Intent, State und Effect als getrennte Kommunikationswege unterscheiden.
 * - CameraX-Use-Cases an den Lebenszyklus binden und Ressourcen freigeben.
 * - Zweistufiges Speichern mit privater Datei bzw. IS_PENDING verstehen.
 * - Entscheiden, wann ein UseCase sinnvoll ist und wann nicht.
 * - Scopes nach ihrer Aufgabe wählen (viewModelScope und finishScope).
 * - Callback-APIs mit Coroutinen verbinden.
 * - Berechtigungsergebnisse als einfache Daten ins ViewModel geben.
 */
