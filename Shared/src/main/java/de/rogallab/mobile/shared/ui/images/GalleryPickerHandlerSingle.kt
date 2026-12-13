package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Stellt die Aktion zum Öffnen des Photo Pickers für ein Bild bereit. Liefert eine
 * ausgewählte Content-URI an den aktuellen Callback. Die Übernahme in den privaten Speicher
 * ist Aufgabe des Aufrufers.
 */
@Composable
fun GalleryPickerHandlerSingle(
   onImageSelected: (Uri) -> Unit,
   content: @Composable (GalleryPickerActions) -> Unit,
) {
   // Auch nach einer Recomposition steht der aktuelle Callback zur Verfügung.
   val currentOnImageSelected = rememberUpdatedState(onImageSelected)
   val imageRequest = remember {
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
   }
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
   ) { uri ->
      // Ohne ausgewähltes Bild wird kein Callback aufgerufen.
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
 * - PickVisualMedia liefert höchstens eine Content-URI.
 * - Erst selectFromGallery öffnet den Photo Picker.
 * - Das ViewModel kopiert das gewählte Bild über IImageFileStorage.
 */
