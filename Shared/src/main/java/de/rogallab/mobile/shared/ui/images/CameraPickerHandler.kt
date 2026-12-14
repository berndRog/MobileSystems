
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
 * Didaktik und Lernziele
 *
 * - CameraPickerHandler kapselt den technischen Ablauf einer Kameraaufnahme
 *   mit der Android Activity Result API.
 *
 * - Anders als bei der Galerie muss die Zieldatei bereits vor dem Start
 *   der externen Kamera-Anwendung vorbereitet werden.
 *
 * - Der erfolgreiche Ablauf ist:
 *
 *      takePhoto()
 *          -> IImageFileStorage.createCameraImageFile()
 *          -> CameraImageFile
 *               imagePath
 *               contentUri
 *          -> launcher.launch(cameraImageFile.contentUri)
 *          -> Externe Kamera-Anwendung
 *          -> TakePicture result = true
 *          -> confirmCameraImageFile(imagePath)
 *          -> onPhotoStored(confirmedImagePath)
 *
 * - CameraImageFile enthält zwei Referenzen auf dasselbe Bild:
 *
 *      contentUri
 *          FileProvider-URI für die externe Kamera-Anwendung.
 *
 *      imagePath
 *          Interner Dateipfad für die weitere Verarbeitung.
 *
 * - ActivityResultContracts.TakePicture liefert nur Boolean.
 *   Der Dateipfad muss deshalb separat gespeichert werden.
 *
 * - Die Zustandsverwaltung unterscheidet drei Phasen:
 *
 *      isPreparing
 *          Die vorläufige Zieldatei wird erzeugt.
 *
 *      pendingCameraImagePath != null
 *          Die Datei wurde vorbereitet und das Kameraergebnis
 *          steht noch aus.
 *
 *      isProcessing
 *          Der Handler prüft die Datei oder versucht, sie zu löschen.
 *
 * - isBusy wird aus diesen Zuständen abgeleitet:
 *
 *      isBusy = isPreparing ||
 *               pendingCameraImagePath != null ||
 *               isProcessing
 *
 * - remember wird für kurzlebige Coroutine-Zustände verwendet.
 *
 * - rememberSaveable bewahrt den ausstehenden Dateipfad bei einer Neuerstellung
 *   der Activity, sofern Android den Saveable State wiederherstellt.
 *
 * - rememberUpdatedState stellt den Callbacks die aktuellen
 *   Referenzen auf Storage und Callback-Funktionen bereit.
 *
 * - Bei erfolgreicher Aufnahme wird die Datei zunächst bestätigt.
 *   Erst danach wird der interne Dateipfad weitergegeben.
 *
 * - Nach einem negativen Ergebnis oder einer fehlgeschlagenen
 *   Bestätigung versucht der Handler, die vorläufige Datei zu löschen.
 *   Fehler aus diesem Löschversuch meldet er über onError.
 *
 * - try/finally sorgt dafür, dass die kurzlebigen Zustände
 *   nach der jeweiligen Operation zurückgesetzt werden.
 *
 * - CameraPickerHandler verwaltet nur die technische Lebensdauer
 *   der Kamera-Datei bis zu ihrer Bestätigung.
 *
 * - Danach übernimmt ImageEdit die Lebensdauer des Bildes
 *   innerhalb der Edit-Session.
 *
 * - PersonAdapter erhält lediglich CameraPickerActions:
 *
 *      isBusy
 *      takePhoto()
 *
 *   sowie über onPhotoStored den bestätigten Dateipfad.
 *
 * Lernziele:
 *
 * - ActivityResultContracts.TakePicture in Compose verwenden.
 * - FileProvider-URI und internen Dateipfad unterscheiden.
 * - Asynchrone Activity-Ergebnisse einer Datei zuordnen.
 * - remember und rememberSaveable gezielt einsetzen.
 * - Zusammengesetzte UI-Zustände ableiten statt doppelt speichern.
 * - Vorläufige Dateien nach Abbruch oder Fehler aufräumen.
 * - Technische Dateioperationen von der Edit-Session trennen.
 */
