package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.images.ImageRenderer

@Composable
fun PersonCard(
   firstName: String,         // State ↓
   lastName: String,          // State ↓
   email: String?,            // State ↓
   phone: String?,            // State ↓
   imagePath: String?,        // State ↓
   onUpdate: () -> Unit,      // Event ↑
   onRemove: () -> Unit,      // Event ↑
   modifier: Modifier = Modifier
) {
   val tag = "<-PersonCard"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   Card(
      modifier = modifier
         .height(80.dp)
         .fillMaxWidth(),
      shape = RoundedCornerShape(percent = 10),
      onClick = { onUpdate() }
   ) {
      Row(
         modifier = Modifier.padding(all = 4.dp).fillMaxSize(),
         verticalAlignment = Alignment.CenterVertically,
      ) {
         ImageRenderer(
            modifier = Modifier.weight(0.20f),
            imageVector = Icons.Default.AccountCircle,
            imagePath = imagePath,
            contentDescription = stringResource(R.string.image)
         )

         Column(
            modifier = Modifier.weight(0.70f).padding(start = 8.dp)
         ) {
            Text(
               text = "$firstName $lastName",
               style = MaterialTheme.typography.bodyLarge,
            )
            // Optionale Werte erscheinen nur, wenn es sie gibt. Eine leere
            // Zeile würde die Karte unnötig füllen.
            email?.let { email ->
               Text(
                  text = email,
                  style = MaterialTheme.typography.bodySmall
               )
            }
            phone?.let { phone ->
               Text(
                  text = phone,
                  style = MaterialTheme.typography.bodySmall
               )
            }
         }

         // Ein Icon ohne Text braucht eine Beschreibung für den Screenreader.
         IconButton(
            modifier = Modifier.weight(0.10f),
            onClick = { onRemove() }   // Event ↑
         ) {
            Icon(
               modifier = Modifier
                  .size(32.dp)
                  .background(Color.White),
               imageVector = Icons.Filled.Close,
               contentDescription = stringResource(R.string.action_delete)
            )
         }
      }
   }
}

/*
 * Didaktik
 * Eine Card fasst zusammen, was zu einer Person gehört. Row und Column ordnen
 * den Inhalt an. Mit weight teilen sich Bild, Text und Button die Breite.
 *
 * Die Textgrößen kommen aus MaterialTheme.typography. Der Name verwendet
 * bodyLarge, E-Mail und Telefon verwenden bodySmall. Wichtiges fällt dadurch
 * zuerst auf.
 *
 * PersonCard erhält nur einzelne Werte und Callbacks. Sie kennt weder Person
 * noch ViewModel.
 *
 * Lernziele
 * - Sie können den Inhalt einer Card mit Row, Column und weight anordnen.
 * - Sie können Textstile aus dem Theme statt fester Größen verwenden.
 */
