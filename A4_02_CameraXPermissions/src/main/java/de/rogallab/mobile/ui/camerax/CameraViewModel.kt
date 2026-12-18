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

// =====================================================================================
// CameraViewModel – overview
//
//   1. Setup       state and the scope for finishing work
//   2. CameraX     use cases: Preview, ImageCapture, VideoCapture
//   3. Lifecycle   bind the camera to the screen and release it again
//   4. Intents     single entry point for all user actions
//   5. Photo       capture into a private file, then PhotoUcSave
//   6. Video       record directly into MediaStore, then VideoUcFinish
//   7. Cleanup     onCleared() and helpers
//
// Android Studio: Ctrl+Shift+Minus (macOS: Cmd+Shift+Minus) collapses all regions,
// Ctrl+Shift+Plus expands them again.
// =====================================================================================
class CameraViewModel(
   application: Application,
   // data sources (Shared)
   private val imageFileStorage: IImageFileStorage,
   private val videoMediaStore: IVideoMediaStore,
   // use cases (domain)
   private val photoUcSave: PhotoUcSave,
   private val videoUcFinish: VideoUcFinish,
   // UI support: texts and one-time effects
   strings: IStringProvider,
   effectDelegate: EffectDelegate<CameraEffect>,
) : AndroidViewModel(application),
   IEffectSource<CameraEffect> by effectDelegate {

   //region 1. Setup – state and scopes ---------------------------------------------

   private val effectsOut = EffectDispatcher(
      _scope = viewModelScope,
      _effectDelegate = effectDelegate,
      _stringProvider = strings,
      _errorEffect = { CameraEffect.ShowError(it) },
      _messageEffect = { CameraEffect.ShowMessage(it) },
      _tag = TAG,
   )

   // State: the only persistent output of this ViewModel
   private val state = MutableStateFlow(CameraUiState())
   val stateFlow: StateFlow<CameraUiState> = state.asStateFlow()

   // Two scopes with different tasks:
   //   viewModelScope -> preparation, cancelled together with the ViewModel
   //   finishScope    -> finishing work, must complete even after onCleared(),
   //                     otherwise a hidden video or a private file is left behind
   private val finishScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

   //endregion

   //region 2. CameraX – use cases --------------------------------------------------

   // Preview (viewfinder): publishes its SurfaceRequest as part of the UI state.
   private val preview = Preview.Builder().build().apply {
      setSurfaceProvider { request ->
         state.update { it.copy(surfaceRequest = request) }
      }
   }

   // ImageCapture (photo)
   private val imageCapture = ImageCapture.Builder().build()

   // VideoCapture (video): the Recorder chooses HD or the next possible quality.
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

   // Exception to the intent rule: this is a suspend function bound to the lifecycle
   // of the composition, not a user action. It suspends until the caller is cancelled.
   //
   //   awaitInstance -> unbindAll -> bindToLifecycle -> awaitCancellation
   //                                                    ... screen is left ...
   //                                                 -> finally: unbindAll
   suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
      try {
         val provider = ProcessCameraProvider.awaitInstance(getApplication())
         try {
            provider.unbindAll()
            provider.bindToLifecycle(
               lifecycleOwner,
               CameraSelector.DEFAULT_BACK_CAMERA,
               preview,
               imageCapture,
               videoCapture,
            )
            awaitCancellation()
         }
         finally {
            // Der Screen gibt die Kamera auch bei einem Bindefehler frei.
            provider.unbindAll()
         }
      }
      catch (cancelled: CancellationException) { throw cancelled }
      catch (exception: Exception) {
         effectsOut.showError(R.string.camera_unavailable, exception)
      }
   }

   //endregion

   //region 4. Intents – entry point for user actions -------------------------------

   // Dispatcher: single public entry point for all events coming from the UI layer.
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
   //                   2. CameraX writes into the file
   //   finishPhoto()   3. verify, export, delete       (finishScope)

   private fun takePhoto() {
      val app = getApplication<Application>()

      viewModelScope.launch {
         // 1. Create an empty private JPEG file as the target of the capture.
         val imagePath = imageFileStorage.createPrivateImageFile()
            .getOrElse { throwable ->
               effectsOut.showError(R.string.camera_photo_failed, throwable)
               return@launch
            }

         // 2. CameraX writes the JPEG directly into the private file.
         val output = ImageCapture.OutputFileOptions.Builder(File(imagePath)).build()

         try {
            imageCapture.takePicture(
               output,
               ContextCompat.getMainExecutor(app),
               object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                     finishScope.launch { finishPhoto(imagePath) }
                  }

                  override fun onError(exception: ImageCaptureException) {
                     finishScope.launch {
                        // Remove the empty private file of the failed capture.
                        imageFileStorage.deleteImageFromAppStorage(imagePath)
                        effectsOut.showError(R.string.camera_photo_failed, exception)
                     }
                  }
               }
            )
         }
         catch (exception: Exception) {
            // takePicture could not even be started: discard the private file.
            imageFileStorage.deleteImageFromAppStorage(imagePath)
            effectsOut.showError(R.string.camera_photo_failed, exception)
         }
      }
   }

   // 3. Verify the private file, export it to the gallery, remove the private copy.
   private suspend fun finishPhoto(imagePath: String) {
      photoUcSave(imagePath, ALBUM, "IMG_${timestamp()}")
         .onSuccess { effectsOut.showMessage(R.string.camera_photo_saved) }
         .onFailure { effectsOut.showError(R.string.camera_photo_failed, it) }
   }

   //endregion

   //region 6. Video – MediaStore entry, then VideoUcFinish -------------------------
   //
   //   toggleRecording()  running? -> stop()                      (Finalize follows)
   //                      1. hidden MediaStore entry (IS_PENDING)  (viewModelScope)
   //                      2. Recorder writes into its descriptor
   //   finishVideo()      3. publish or discard                    (finishScope)

   private var activeRecording: Recording? = null  // != null while recording
   private var pendingVideo: PendingVideo? = null  // hidden entry of the recording
   private var isPreparingVideo = false            // guards against double clicks

   // The caller checks RECORD_AUDIO, without it the video is recorded without sound.
   @SuppressLint("MissingPermission")
   private fun toggleRecording(audioGranted: Boolean) {
      // A recording is running: stop it, the Finalize event ends the recording.
      val running = activeRecording
      if (running != null) {
         running.stop()
         return
      }
      if (isPreparingVideo) return
      isPreparingVideo = true

      viewModelScope.launch {
         val app = getApplication<Application>()

         // 1. Hidden MediaStore entry plus writable descriptor.
         val pending = videoMediaStore
            .createPendingVideo(groupName = ALBUM, fileName = "VID_${timestamp()}")
            .getOrElse {
               effectsOut.showError(R.string.camera_video_failed, it)
               isPreparingVideo = false
               return@launch
            }
         pendingVideo = pending

         // 2. The recorder writes directly into the descriptor.
         try {
            val output = FileDescriptorOutputOptions.Builder(pending.fileDescriptor).build()
            var prepared = recorder.prepareRecording(app, output)
            if (audioGranted) prepared = prepared.withAudioEnabled()

            activeRecording = prepared.start(ContextCompat.getMainExecutor(app)) { event ->
               when (event) {
                  is VideoRecordEvent.Start ->
                     state.update { it.copy(isRecording = true) }

                  is VideoRecordEvent.Finalize -> {
                     activeRecording = null
                     state.update { it.copy(isRecording = false) }
                     val finished = pendingVideo
                     pendingVideo = null
                     finishScope.launch { finishVideo(finished, event) }
                  }

                  else -> Unit
               }
            }
         }
         catch (exception: Exception) {
            // Recording could not be started: discard the hidden entry.
            pendingVideo = null
            pending.close()
            videoMediaStore.deleteVideoFromMediaStore(pending.uri)
            effectsOut.showError(R.string.camera_video_failed, exception)
         }
         finally {
            isPreparingVideo = false
         }
      }
   }

   // 3. Publish a finished video or discard a failed one.
   private suspend fun finishVideo(
      pending: PendingVideo?,
      event: VideoRecordEvent.Finalize,
   ) {
      if (pending == null) return
      val usable = isUsableRecording(event.error)
      if (!usable) Alog.e(TAG, "recording failed, error code ${event.error}")

      videoUcFinish(pending, recordedSuccessfully = usable)
         .onSuccess { uri ->
            Alog.v(TAG, "video published, lastVideoUri = $uri")
            // Remember the published video so that the viewer can open it directly.
            state.update { it.copy(lastVideoUri = uri) }
            effectsOut.showMessage(R.string.camera_video_saved)
         }
         .onFailure { effectsOut.showError(R.string.camera_video_failed, it) }
   }

   //endregion

   //region 7. Cleanup and helpers --------------------------------------------------

   override fun onCleared() {
      activeRecording?.stop()           // Finalize still runs and publishes the video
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

internal fun isUsableRecording(error: Int): Boolean =
   error == VideoRecordEvent.Finalize.ERROR_NONE ||
      error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE

/*
 * Didaktik / Lernziele:
 *
 * - Gliederung: Das ViewModel ist in sieben Abschnitte (Regions) geteilt. In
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
 *   (OnImageSavedCallback, VideoRecordEvent). Die Coroutine im finishScope
 *   sendet den Effect über die suspendierenden Methoden von EffectDispatcher.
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
