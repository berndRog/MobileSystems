package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

// Wählt ein Bild und leitet dessen Content-Uri weiter.
@Composable
fun GalleryPickerHandlerSingle(
   onImageSelected: (Uri) -> Unit,
   content: @Composable (GalleryPickerActions) -> Unit,
) {
   // Den neuesten Callback nach Recomposition verfügbar halten.
   val currentOnImageSelected = rememberUpdatedState(onImageSelected)
   val imageRequest = remember {
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
   }
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
   ) { uri ->
      // Das Schließen des Pickers erzeugt kein Ereignis.
      uri?.let { currentOnImageSelected.value(it) }
   }
   content(GalleryPickerActions(
      selectFromGallery = {
         launcher.launch(imageRequest)
      },
   ))
}

/*
 * Didaktik und Lernziele
 *
 * - PickVisualMedia liefert höchstens eine Content-Uri.
 * - Erst selectFromGallery öffnet den Photo Picker.
 * - Das ViewModel kopiert das gewählte Bild über IImageFileStorage.
 */
