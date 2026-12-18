package de.rogallab.mobile.shared.ui.images

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.R
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-ImageSelectionBtns"

/**
 * Bietet Galerie- und Kameraaktionen an. Die Aktion zum Entfernen
 * erscheint nur, wenn [imagePath] einen nicht leeren Wert enthält.
 * [enabled] gilt für alle Buttons.
 */
@Composable
fun ImageSelectionButtons(
   modifier: Modifier = Modifier,
   imagePath: String?,
   enabled: Boolean = true,
   onSelectPhoto: () -> Unit,
   onTakePhoto: () -> Unit,
   onRemovePhoto: () -> Unit,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val cCount = remember { mutableIntStateOf(0) }
   SideEffect { Alog.c(TAG, "Composition #${cCount.intValue++}") }

   Column(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(
         8.dp,
         Alignment.CenterVertically
      ),
   ) {
      // Ein Bild aus der Galerie auswählen.
      Button(
         modifier = Modifier.fillMaxWidth(),
         onClick = onSelectPhoto,
         enabled = enabled,
      ) {
         Text(stringResource(R.string.action_select_photo))
      }
      // Ein Foto mit der Kamera aufnehmen.
      Button(
         modifier = Modifier.fillMaxWidth(),
         onClick = onTakePhoto,
         enabled = enabled,
      ) {
         Text(stringResource(R.string.action_take_photo))
      }

      // Der Button zum Entfernen erscheint nur bei vorhandenem Bildpfad.
      if (!imagePath.isNullOrBlank()) {
         OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = onRemovePhoto,
            enabled = enabled,
         ) {
            Text(stringResource(R.string.action_remove_photo))
         }
      }
   }
}
