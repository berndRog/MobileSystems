package de.rogallab.mobile.ui.camerax

import android.annotation.SuppressLint
import android.app.Application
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
import de.rogallab.mobile.shared.ui.effects.EffectDispatcher
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Überblick über die sieben Regions:
//   1. Setup       Zustand und Scope für den Abschluss
//   2. CameraX     Use Cases Preview, ImageCapture und VideoCapture
//   3. Lifecycle   Kamera an den Screen binden und wieder freigeben
//   4. Intents     einziger Eingang für Aktionen des Nutzers
//   5. Foto        private Datei, dann PhotoUcSave
//   6. Video       direkt in den MediaStore, dann VideoUcFinish
//   7. Aufräumen   onCleared() und Hilfsfunktionen
// Strg+Umschalt+Minus (macOS: Cmd+Umschalt+Minus) klappt alle Regions zu.
class CameraViewModel(
   application: Application,
   // Datenquellen aus Shared
   private val _imageFileStorage: IImageFileStorage,
   private val _videoMediaStore: IVideoMediaStore,
   // Use Cases
   private val _photoUcSave: PhotoUcSave,
   private val _videoUcFinish: VideoUcFinish,
   // Texte und Effects
   strings: IStringProvider,
   effectDelegate: EffectDelegate<CameraEffect>,
) : AndroidViewModel(application),
   IEffectSource<CameraEffect> by effectDelegate {

   //region 1. Setup – Zustand und Scopes

   private val _effects = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { CameraEffect.ShowError(it) },
      _messageEffect = { CameraEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // Der UiState ist die einzige dauerhafte Ausgabe des ViewModels.
   private val _stateFlow = MutableStateFlow(CameraUiState())
   val stateFlow: StateFlow<CameraUiState> = _stateFlow.asStateFlow()

   // viewModelScope bereitet vor und endet mit dem ViewModel. finishScope
   // schließt ab und läuft auch nach onCleared() weiter. Sonst blieben ein
   // verstecktes Video oder eine private Datei zurück.
   private val _finishScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

   //endregion

   //region 2. CameraX – Use Cases

   // Preview für den Sucher. Der SurfaceRequest wird Teil des UiState.
   private val _preview = Preview.Builder().build().apply {
      setSurfaceProvider { request ->
         _stateFlow.update { it.copy(surfaceRequest = request) }
      }
   }

   // ImageCapture für Fotos
   private val _imageCapture = ImageCapture.Builder().build()

   // VideoCapture für Videos. Der Recorder wählt HD oder die nächste
   // mögliche Qualität.
   private val _recorder = Recorder.Builder()
      .setQualitySelector(
         QualitySelector.from(
            Quality.HD,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
         ),
      )
      .build()

   private val _videoCapture = VideoCapture.withOutput(_recorder)

   //endregion

   //region 3. Lifecycle – Kamera an den Screen binden

   // Ausnahme von der Intent-Regel: Das ist keine Aktion des Nutzers. Die
   // Funktion wartet, bis Compose den aufrufenden Effect abbricht.
   //   awaitInstance -> unbindAll -> bindToLifecycle -> awaitCancellation
   //   Screen verlassen -> finally: unbindAll
   suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
      try {
         val provider = ProcessCameraProvider.awaitInstance(getApplication())
         try {
            provider.unbindAll()
            provider.bindToLifecycle(
               lifecycleOwner,
               CameraSelector.DEFAULT_BACK_CAMERA,
               _preview,
               _imageCapture,
               _videoCapture,
            )
            awaitCancellation()
         }
         finally {
            // Die Kamera wird auch bei einem Bindefehler freigegeben.
            provider.unbindAll()
         }
      }
      catch (cancelled: CancellationException) { throw cancelled }
      // Ein Gerät ohne passende Kamera meldet den Fehler, statt abzustürzen.
      catch (exception: Exception) {
         _effects.showError(R.string.camera_unavailable, exception)
      }
   }

   //endregion

   //region 4. Intents – Eingang für Aktionen des Nutzers

   // Einziger Eingang für alle Aktionen aus der UI.
   fun onIntent(intent: CameraIntent) {
      when (intent) {
         CameraIntent.TakePhoto -> takePhoto()
         is CameraIntent.ToggleRecording -> toggleRecording(intent.audioGranted)
      }
   }

   //endregion

   //region 5. Foto – private Datei, dann PhotoUcSave
   //   takePhoto()     1. leere private JPEG-Datei     (viewModelScope)
   //                   2. CameraX schreibt in die Datei
   //   finishPhoto()   3. prüfen, exportieren, löschen (finishScope)

   private fun takePhoto() {
      val app = getApplication<Application>()

      viewModelScope.launch {
         // 1. Leere private JPEG-Datei als Ziel der Aufnahme.
         val imagePath = _imageFileStorage.createPrivateImageFile()
            .getOrElse { throwable ->
               _effects.showError(R.string.camera_photo_failed, throwable)
               return@launch
            }

         // 2. CameraX schreibt das JPEG direkt in die private Datei.
         val output = ImageCapture.OutputFileOptions.Builder(File(imagePath)).build()

         try {
            _imageCapture.takePicture(
               output,
               ContextCompat.getMainExecutor(app),
               object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                     _finishScope.launch { finishPhoto(imagePath) }
                  }

                  override fun onError(exception: ImageCaptureException) {
                     _finishScope.launch {
                        // Die leere Datei der gescheiterten Aufnahme löschen.
                        _imageFileStorage.deleteImageFromAppStorage(imagePath)
                        _effects.showError(R.string.camera_photo_failed, exception)
                     }
                  }
               },
            )
         }
         catch (exception: Exception) {
            // takePicture startet nicht. Die private Datei wird gelöscht.
            _imageFileStorage.deleteImageFromAppStorage(imagePath)
            _effects.showError(R.string.camera_photo_failed, exception)
         }
      }
   }

   // 3. Datei prüfen, in die Galerie exportieren, private Kopie löschen.
   private suspend fun finishPhoto(imagePath: String) {
      _photoUcSave(imagePath, ALBUM, "IMG_${timestamp()}")
         .onSuccess { _effects.showMessage(R.string.camera_photo_saved) }
         .onFailure { _effects.showError(R.string.camera_photo_failed, it) }
   }

   //endregion

   //region 6. Video – MediaStore-Eintrag, dann VideoUcFinish
   //   toggleRecording()  läuft? -> stop()             (Finalize folgt)
   //                      1. versteckter Eintrag       (viewModelScope)
   //                      2. Recorder schreibt in den Descriptor
   //   finishVideo()      3. veröffentlichen/verwerfen (finishScope)

   // activeRecording und pendingVideo sind nur während einer Aufnahme
   // gesetzt. isPreparingVideo schützt vor Doppelklicks.
   private var _activeRecording: Recording? = null
   private var _pendingVideo: PendingVideo? = null
   private var _isPreparingVideo = false

   // Der Aufrufer prüft RECORD_AUDIO. Ohne Recht entsteht ein Video ohne Ton.
   @SuppressLint("MissingPermission")
   private fun toggleRecording(audioGranted: Boolean) {
      // Eine Aufnahme läuft: stop(). Erst Finalize beendet die Aufnahme.
      val running = _activeRecording
      if (running != null) {
         running.stop()
         return
      }
      if (_isPreparingVideo) return
      _isPreparingVideo = true

      viewModelScope.launch {
         val app = getApplication<Application>()

         // 1. Versteckter MediaStore-Eintrag mit beschreibbarem Descriptor.
         val pending = _videoMediaStore
            .createPendingVideo(groupName = ALBUM, fileName = "VID_${timestamp()}")
            .getOrElse {
               _effects.showError(R.string.camera_video_failed, it)
               _isPreparingVideo = false
               return@launch
            }
         _pendingVideo = pending

         // 2. Der Recorder schreibt direkt in den Descriptor.
         try {
            val output = FileDescriptorOutputOptions.Builder(pending.fileDescriptor).build()
            var prepared = _recorder.prepareRecording(app, output)
            if (audioGranted) prepared = prepared.withAudioEnabled()

            _activeRecording = prepared.start(ContextCompat.getMainExecutor(app)) { event ->
               when (event) {
                  is VideoRecordEvent.Start ->
                     _stateFlow.update { it.copy(isRecording = true) }

                  is VideoRecordEvent.Finalize -> {
                     _activeRecording = null
                     _stateFlow.update { it.copy(isRecording = false) }
                     val finished = _pendingVideo
                     _pendingVideo = null
                     _finishScope.launch { finishVideo(finished, event) }
                  }

                  else -> Unit
               }
            }
         }
         catch (exception: Exception) {
            // Die Aufnahme ist nicht gestartet. Der Eintrag wird verworfen.
            _pendingVideo = null
            pending.close()
            _videoMediaStore.deleteVideoFromMediaStore(pending.uri)
            _effects.showError(R.string.camera_video_failed, exception)
         }
         finally {
            _isPreparingVideo = false
         }
      }
   }

   // 3. Ein fertiges Video veröffentlichen oder ein gescheitertes verwerfen.
   private suspend fun finishVideo(
      pending: PendingVideo?,
      event: VideoRecordEvent.Finalize,
   ) {
      if (pending == null) return
      // Auch eine durch Drehen beendete Aufnahme kann brauchbar sein.
      val usable = isUsableRecording(event.error)
      if (!usable) Alog.e(TAG, "recording failed, error code ${event.error}")

      _videoUcFinish(pending, recordedSuccessfully = usable)
         .onSuccess { uri ->
            Alog.v(TAG, "video published, lastVideoUri = $uri")
            // Der Viewer kann das letzte Video direkt öffnen.
            _stateFlow.update { it.copy(lastVideoUri = uri) }
            _effects.showMessage(R.string.camera_video_saved)
         }
         .onFailure { _effects.showError(R.string.camera_video_failed, it) }
   }

   //endregion

   //region 7. Aufräumen und Hilfsfunktionen

   override fun onCleared() {
      _activeRecording?.stop()           // Finalize veröffentlicht noch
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

// ERROR_SOURCE_INACTIVE: Die Kamera wurde freigegeben, etwa beim Drehen.
// Die Datei bis dahin ist laut CameraX trotzdem verwendbar.
internal fun isUsableRecording(error: Int): Boolean =
   error == VideoRecordEvent.Finalize.ERROR_NONE ||
      error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE

/*
 * Didaktik
 * Das CameraViewModel folgt dem Muster der übrigen ViewModels. Die UI sendet
 * Intents. Das ViewModel liefert einen UiState und einmalige Effects. Die
 * Frage für State oder Effect lautet: Soll die Information eine Drehung
 * überstehen? lastVideoUri ist deshalb State, „Video gespeichert“ ein Effect.
 *
 * CameraX bindet drei Use Cases an einen LifecycleOwner: Preview, ImageCapture
 * und VideoCapture. bindToCamera ist keine Nutzeraktion. Die Funktion lebt so
 * lange wie der Effect im Adapter und gibt die Kamera danach frei.
 *
 * Fotos entstehen zuerst privat und gehen dann in den MediaStore. Videos
 * schreibt der Recorder direkt in einen versteckten Eintrag. Die Use Cases
 * entscheiden am Ende und räumen auf. CameraX bleibt im ViewModel, weil es an
 * Lifecycle und UI gebunden ist.
 *
 * Zwei Scopes haben verschiedene Aufgaben. viewModelScope bereitet vor und
 * darf abbrechen. _finishScope stellt einen sauberen Endzustand her und läuft
 * deshalb weiter. Der SupervisorJob hält einen Fehler von anderen Jobs fern.
 *
 * CameraX meldet Ergebnisse über Callbacks. Der Callback startet eine
 * Coroutine im _finishScope. Dort sendet der EffectDispatcher die Meldung.
 *
 * Ein Video ist erst bei VideoRecordEvent.Finalize fertig, nicht beim Klick.
 * Endet die Aufnahme durch Drehen oder die Home-Taste, gilt sie trotzdem als
 * brauchbar.
 *
 * Die Berechtigung für das Mikrofon prüft die UI. Das ViewModel erhält nur
 * audioGranted und lässt sich so ohne Gerät testen.
 *
 * AndroidViewModel ist hier eine Vereinfachung, weil CameraX den Context der
 * Application braucht. Sauberer wäre ein eigenes Interface für die Kamera.
 *
 * Lernziele
 * - Sie können CameraX an den Lifecycle binden und die Kamera freigeben.
 * - Sie können Fotos und Videos zweistufig und sicher speichern.
 * - Sie können Scopes nach ihrer Aufgabe wählen.
 */
