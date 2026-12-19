
package de.rogallab.mobile.shared.ui.images

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Bereitet private Kameradateien vor und startet TakePicture mit der
 * zugehörigen FileProvider-URI.
 * @param onPhotoStored Erhält den bestätigten Pfad, sobald die Aufnahme
 *    eine gültige Datei geliefert hat.
 * @param onError Meldet Fehler bei Vorbereitung, Start,
 *    Bestätigung oder Bereinigung.
 * @param content Erhält die Startaktion und den Busy-Zustand für den UI-Slot.
 */
@Composable
fun CameraPickerHandler(
   imageFileStorage: IImageFileStorage,
   onPhotoStored: (String) -> Unit,
   onError: (Throwable) -> Unit,
   content: @Composable (CameraPickerActions) -> Unit,
) {

   // Der Scope endet beim Verlassen der Composition.
   val coroutineScope = rememberCoroutineScope()

   // Späte Activity Results verwenden den aktuellen Speicher
   // und die aktuellen Callbacks.
   val currentImageFileStorage by rememberUpdatedState(imageFileStorage)
   val currentOnPhotoStored by rememberUpdatedState(onPhotoStored)
   val currentOnError by rememberUpdatedState(onError)

   // Vorbereitung und Ergebnisverarbeitung haben nur kurzlebigen Zustand.
   // Ihre Coroutines enden mit der Composition.
   var isPreparing by remember { mutableStateOf(false) }
   var isProcessing by remember { mutableStateOf(false) }

   // Saveable State verknüpft ein späteres Kameraergebnis mit
   // dem noch offenen Pfad.
   // Das Ergebnis von TakePicture enthält nur einen Boolean.
   var pendingCameraImagePath by rememberSaveable {
      mutableStateOf<String?>(null)
   }

   // Busy ergibt sich aus Vorbereitung, ausstehender Aufnahme
   // und Ergebnisverarbeitung.
   val isBusy = isPreparing ||
      pendingCameraImagePath != null ||
      isProcessing

   // Der Launcher verbindet die vorbereitete URI mit dem späteren
   // Activity Result.
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.TakePicture(),
   ) { success ->

      // Während der Auswertung darf keine neue Aufnahme beginnen.
      isProcessing = true

      // Die Ergebnisverarbeitung übernimmt den Pfad, bevor der gespeicherte
      // Verweis gelöscht wird.
      val imagePath = pendingCameraImagePath
      pendingCameraImagePath = null

      coroutineScope.launch {
         try {
            if (success && imagePath != null) {

               // Eine erfolgreiche Rückmeldung der Kamera reicht
               // allein noch nicht aus.
               currentImageFileStorage
                  // Die private Bilddatei muss existieren
                  // und darf nicht leer sein.
                  .confirmCameraImageFile(imagePath)

                  .onSuccess { confirmedImagePath ->
                     // Der Aufrufer erhält nur einen bestätigten internen Pfad.
                     currentOnPhotoStored(confirmedImagePath)
                  }

                  .onFailure { throwable ->
                     // Scheitert die Bestätigung, wird die vorläufige
                     // Datei nach Möglichkeit gelöscht.
                     currentImageFileStorage
                        .deleteImageFromAppStorage(imagePath)
                        .onFailure(currentOnError)
                     currentOnError(throwable)
                  }
            }
            else {

               // Bei fehlgeschlagener oder abgebrochener Aufnahme
               // entfällt die Bestätigung.
               currentImageFileStorage
                  .deleteImageFromAppStorage(imagePath)
                  .onFailure(currentOnError)
            }
         }
         finally {
            // Auch bei Fehlern wird das Flag im finally-Block zurückgesetzt.
            isProcessing = false
         }
      }
   }

   // Der Adapter erhält die Startaktion und den Busy-Zustand.
   val actions = CameraPickerActions(
      isBusy = isBusy,

      takePhoto = {

         // Eine neue Aufnahme ist erst nach Abschluss
         // des laufenden Vorgangs möglich.
         if (!isBusy) {
            isPreparing = true

            coroutineScope.launch {
               try {
                  // Die Kamera-App braucht eine bereits vorbereitete Zieldatei.
                  val cameraImageFile = currentImageFileStorage
                     .createCameraImageFile()
                     .getOrElse { throwable ->
                        currentOnError(throwable)
                        return@launch
                     }

                  // Der gespeicherte Pfad verbindet die Aufnahme mit ihrem
                  // späteren Ergebnis.
                  pendingCameraImagePath = cameraImageFile.imagePath

                  try {
                     // Die externe Kamera erhält die URI,
                     // über die sie das Bild speichert.
                     launcher.launch(cameraImageFile.contentUri)
                  }
                  catch (exception: Exception) {

                     // Ist der Start fehlgeschlagen, verwerfen wir den Pfad
                     // und versuchen, die Datei zu löschen.
                     pendingCameraImagePath = null

                     currentImageFileStorage
                        .deleteImageFromAppStorage(cameraImageFile.imagePath)
                        .onFailure(currentOnError)

                     if (exception is CancellationException) {
                        throw exception
                     }
                     currentOnError(exception)
                  }
               }
               finally {
                  // Die Vorbereitung endet auch bei einer Exception.
                  isPreparing = false
               }
            }
         }
      },
   )

   // Der aufrufende UI-Slot entscheidet, wie er die Aktionen anbietet.
   content(actions)
}

/*
 * Didaktik
 * CameraPickerHandler steuert ein Foto mit der Activity Result API. Anders
 * als bei der Galerie muss die Zieldatei schon vor dem Start der Kamera-App
 * bereitstehen.
 *
 * Der Ablauf bei Erfolg:
 *
 *    takePhoto()
 *       -> IImageFileStorage.createCameraImageFile()
 *       -> launcher.launch(cameraImageFile.contentUri)
 *       -> Kamera-App
 *       -> TakePicture liefert true
 *       -> confirmCameraImageFile(imagePath)
 *       -> onPhotoStored(confirmedImagePath)
 *
 * CameraImageFile nennt dasselbe Bild auf zwei Arten. contentUri ist die
 * FileProvider-URI für die Kamera-App. imagePath ist der interne Pfad für
 * die App. TakePicture liefert nur ein Boolean. Den Pfad muss der Handler
 * deshalb selbst aufheben.
 *
 * Der Handler kennt drei Phasen:
 *
 *    isPreparing                     -> die Zieldatei entsteht
 *    pendingCameraImagePath != null  -> die Kamera läuft
 *    isProcessing                    -> der Handler prüft oder löscht
 *
 * isBusy wird daraus berechnet und nicht extra gespeichert.
 *
 * remember hält die kurzen Zustände während einer Coroutine.
 * rememberSaveable hält den Pfad, wenn die Activity neu entsteht.
 * rememberUpdatedState liefert den Callbacks immer die aktuellen
 * Referenzen.
 *
 * Bei Erfolg bestätigt der Handler die Datei und gibt erst dann den Pfad
 * weiter. Bei Abbruch oder Fehler versucht er, die vorläufige Datei zu
 * löschen. Scheitert das, meldet er es über onError. try/finally setzt die
 * kurzen Zustände danach immer zurück.
 *
 * Nach der Bestätigung gehört die Datei dem Aufrufer. Der Adapter sieht nur
 * CameraPickerActions mit isBusy und takePhoto() sowie den Pfad aus
 * onPhotoStored.
 *
 * Lernziele
 * - Sie können TakePicture in Compose nutzen und FileProvider-URI und
 *   internen Pfad unterscheiden.
 * - Sie können remember und rememberSaveable gezielt einsetzen.
 * - Sie können eine vorläufige Datei nach Abbruch oder Fehler aufräumen.
 */
