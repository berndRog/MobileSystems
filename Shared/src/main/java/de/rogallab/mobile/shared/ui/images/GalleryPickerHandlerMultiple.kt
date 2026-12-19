package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Öffnet den Photo Picker für eine Mehrfachauswahl. Der Handler
 * reicht ein nicht leeres Ergebnis an den aktuellen Callback weiter.
 * Eine einzelne Auswahl bleibt zulässig.
 * @param maxSelectionCount Obergrenze für den Vertrag zur Mehrfachauswahl.
 *    Der Handler verlangt mindestens zwei Plätze.
 */
@Composable
fun GalleryPickerHandlerMultiple(
   maxSelectionCount: Int,
   onImagesSelected: (List<Uri>) -> Unit,
   content: @Composable (GalleryPickerActions) -> Unit,
) {
   // Der Vertrag für Mehrfachauswahl verlangt mindestens zwei mögliche Plätze.
   require(maxSelectionCount >= 2)
   val currentOnImagesSelected = rememberUpdatedState(onImagesSelected)
   val imageRequest = remember {
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
   }
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(
         maxItems = maxSelectionCount,
      ),
   ) { uris ->
      // Schließt der Benutzer den Picker ohne Auswahl,
      // wird kein Callback aufgerufen.
      if (uris.isNotEmpty()) currentOnImagesSelected.value(uris)
   }
   content(GalleryPickerActions(
      selectFromGallery = { launcher.launch(imageRequest) },
   ))
}

/*
 * Didaktik
 * PickMultipleVisualMedia liefert eine Liste von Content-URIs. Der Aufrufer
 * erlaubt nur so viele Bilder, wie noch Plätze frei sind. Ist nur ein Platz
 * frei, nutzt er GalleryPickerHandlerSingle. Das ViewModel kopiert die
 * Bilder über IImageFileStorage.
 *
 * Lernziele
 * - Sie können mehrere Bilder mit einer Obergrenze auswählen lassen.
 */
