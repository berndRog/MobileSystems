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
 * Zeigt das aktuelle Bild an und reicht alle Bildaktionen
 * über Callbacks weiter.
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
      // Ohne Bildpfad erscheint ein Platzhaltersymbol.
      ImageRenderer(
         modifier = Modifier
            .weight(1f)
            .heightIn(min = 150.dp)
            .height(height),
         imageVector = Icons.Default.AccountCircle,
         imagePath = imagePath,
         contentDescription = fullName,
      )

      // Der Aufrufer bindet die Aktionen für Galerie und Kamera
      // über die Callbacks an.
      // Ein vorhandenes Bild lässt sich außerdem aus der Auswahl entfernen.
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
 * Didaktik
 * ImageSelection zeigt die Bildauswahl und meldet Eingaben über Callbacks.
 * Sie kennt keinen ActivityResultLauncher, keinen IImageFileStorage und
 * kein Koin. Die Picker-Handler verbindet der Adapter.
 *
 * Lernziele
 * - Sie können Anzeige und Android-Technik in getrennten Composables
 *   halten.
 */
