package de.rogallab.mobile.shared.ui.images

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Zeigt das aktuelle Bild und delegiert alle Bildaktionen an Callbacks.
 */
@Composable
fun ImageSelection(
   fullName: String,
   imagePath: String?,
   imageActionsEnabled: Boolean = true,
   height: Dp = 250.dp,
   onSelectPhoto: () -> Unit,
   onTakePhoto: () -> Unit,
   onRemovePhoto: () -> Unit
) {
   Row(
      modifier = Modifier
         .padding(vertical = 16.dp)
         .fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
   ) {
      // Zeigt das aktuelle Bild oder ein Platzhaltericon, wenn kein Bild verfügbar ist.
      ImageRenderer(
         modifier = Modifier
            .weight(1f)
            .heightIn(min = 150.dp)
            .height(height),
         imageVector = Icons.Default.AccountCircle,
         imagePath = imagePath,
         contentDescription = fullName,
      )

      // Zeigt Schaltflächen zur Fotoauswahl aus der Galerie oder
      // zur Aufnahme mit der Kamera oder zum Entfernen eines Fotos.
      ImageSelectionButtons(
         modifier = Modifier
            .weight(1f)
            .heightIn(min = 150.dp)
            .height(height),
         imagePath = imagePath,
         enabled = imageActionsEnabled,
         onSelectPhoto = onSelectPhoto,
         onTakePhoto = onTakePhoto,
         onRemovePhoto = onRemovePhoto,
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - ImageSelection ist jetzt eine rein darstellende Compose-Komponente.
 * - Sie kennt weder ActivityResultLauncher noch IImageFileStorage oder Koin.
 * - GalleryPickerHandlerSingle, GalleryPickerHandlerMultiple und CameraPickerHandler werden im Adapter verbunden.
 */
