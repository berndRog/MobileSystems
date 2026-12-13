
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
 * Kapselt den TakePicture-Activity-Result-Vertrag.
 *
 * Eine Kamera-App benötigt vor dem Start eine Ziel-Uri.
 * Der Handler erstellt über IImageFileStorage eine vorläufige private Datei,
 * startet die Kamera mit deren FileProvider-Uri und bestätigt die Datei
 * nach erfolgreicher Aufnahme.
 *
 * Abgebrochene oder fehlgeschlagene Aufnahmen entfernen die vorläufige Datei.
 */
@Composable
fun CameraPickerHandler(
   imageFileStorage: IImageFileStorage,
   onPhotoStored: (String) -> Unit,
   onError: (Throwable) -> Unit,
   content: @Composable (CameraPickerActions) -> Unit,
) {

   // Einen an dieses Composable gebundenen CoroutineScope erstellen.
   val coroutineScope = rememberCoroutineScope()

   // Die neuesten Referenzen für Activity-Result-Callbacks erhalten.
   val currentImageFileStorage by rememberUpdatedState(imageFileStorage)
   val currentOnPhotoStored by rememberUpdatedState(onPhotoStored)
   val currentOnError by rememberUpdatedState(onError)

   // Kurzlebige Zustände für Vorbereitung und Ergebnisverarbeitung.
   // Diese Coroutines überleben das Verlassen der Composition nicht.
   var isPreparing by remember { mutableStateOf(false) }
   var isProcessing by remember { mutableStateOf(false) }

   // Den ausstehenden Dateipfad über eine Neuerstellung der Activity hinweg erhalten.
   // Der TakePicture-Callback liefert nur einen Boolean.
   var pendingCameraImagePath by rememberSaveable {
      mutableStateOf<String?>(null)
   }

   // Den Busy-State aus den einzelnen Operationszuständen ableiten.
   val isBusy = isPreparing ||
      pendingCameraImagePath != null ||
      isProcessing

   // Den TakePicture-Activity-Result-Vertrag registrieren.
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.TakePicture(),
   ) { success ->

      // Eine neue Operation während der Ergebnisverarbeitung verhindern.
      isProcessing = true

      // Den Pfad vor dem Leeren des gespeicherten Zustands lokal merken.
      val imagePath = pendingCameraImagePath
      pendingCameraImagePath = null

      coroutineScope.launch {
         try {
            if (success && imagePath != null) {

               // Das vorläufige Bild prüfen und abschließen.
               currentImageFileStorage
                  // Prüft, ob die Kamera eine nicht leere private Bilddatei geschrieben hat.
                  .confirmCameraImageFile(imagePath)

                  .onSuccess { confirmedImagePath ->
                     // Nur bestätigte interne Dateipfade weitergeben.
                     currentOnPhotoStored(confirmedImagePath)
                  }

                  .onFailure { throwable ->
                     // Die vorläufige Datei entfernen, wenn die Bestätigung fehlschlägt.
                     currentImageFileStorage
                        .deleteImageFromAppStorage(imagePath)
                        .onFailure(currentOnError)
                     currentOnError(throwable)
                  }
            }
            else {

               // Aufnahme abgebrochen, fehlgeschlagen oder kein ausstehender Pfad verfügbar.
               currentImageFileStorage
                  .deleteImageFromAppStorage(imagePath)
                  .onFailure(currentOnError)
            }
         }
         finally {
            // Die Ergebnisverarbeitung ist abgeschlossen.
            isProcessing = false
         }
      }
   }

   // Ein kleines Aktionsobjekt für die UI bereitstellen.
   val actions = CameraPickerActions(
      isBusy = isBusy,

      takePhoto = {

         // Überlappende Kameraoperationen verhindern.
         if (!isBusy) {
            isPreparing = true

            coroutineScope.launch {
               try {
                  // Die Zieldatei vor dem Start der Kamera erstellen.
                  val cameraImageFile = currentImageFileStorage
                     .createCameraImageFile()
                     .getOrElse { throwable ->
                        currentOnError(throwable)
                        return@launch
                     }

                  // Den Pfad für den späteren Ergebnis-Callback merken.
                  pendingCameraImagePath = cameraImageFile.imagePath

                  try {
                     // Die externe Kamera mit ihrer Ziel-Uri starten.
                     launcher.launch(cameraImageFile.contentUri)
                  }
                  catch (throwable: Exception) {

                     // Der Kamerastart ist fehlgeschlagen. Die vorläufige Datei entfernen.
                     pendingCameraImagePath = null

                     currentImageFileStorage
                        .deleteImageFromAppStorage(cameraImageFile.imagePath)
                        .onFailure(currentOnError)

                     if (throwable is CancellationException) {
                        throw throwable
                     }
                     currentOnError(throwable)
                  }
               }
               finally {
                  // Die Dateivorbereitung ist abgeschlossen.
                  isPreparing = false
               }
            }
         }
      },
   )

   // Die Aktionen an die umgebende UI übergeben.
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
 *          -> cameraLauncher.launch(contentUri)
 *          -> Externe Kamera-Anwendung
 *          -> TakePicture result = true
 *          -> confirmCameraImageFile(imagePath)
 *          -> onPhotoStored(confirmedImagePath)
 *
 * - CameraImageFile enthält zwei Referenzen auf dasselbe Bild:
 *
 *      contentUri
 *          FileProvider-Uri für die externe Kamera-Anwendung.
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
 *          Das Kameraergebnis wird bestätigt oder aufgeräumt.
 *
 * - isBusy wird aus diesen Zuständen abgeleitet:
 *
 *      isBusy = isPreparing ||
 *               pendingCameraImagePath != null ||
 *               isProcessing
 *
 * - remember wird für kurzlebige Coroutine-Zustände verwendet.
 *
 * - rememberSaveable bewahrt den ausstehenden Dateipfad bei einer
 *   Activity-Recreation, soweit der Zustand wiederherstellbar ist.
 *
 * - rememberUpdatedState stellt den Callbacks die aktuellen
 *   Referenzen auf Storage und Callback-Funktionen bereit.
 *
 * - Bei erfolgreicher Aufnahme wird die Datei zunächst bestätigt.
 *   Erst danach wird der interne Dateipfad weitergegeben.
 *
 * - Bei Abbruch oder Fehler wird die vorläufige Datei gelöscht.
 *   Fehler beim Löschen werden über onError gemeldet.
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
 * - FileProvider-Uri und internen Dateipfad unterscheiden.
 * - Asynchrone Activity-Ergebnisse einer Datei zuordnen.
 * - remember und rememberSaveable gezielt einsetzen.
 * - Zusammengesetzte UI-Zustände ableiten statt doppelt speichern.
 * - Vorläufige Dateien nach Abbruch oder Fehler aufräumen.
 * - Technische Dateioperationen von der Edit-Session trennen.
 */
