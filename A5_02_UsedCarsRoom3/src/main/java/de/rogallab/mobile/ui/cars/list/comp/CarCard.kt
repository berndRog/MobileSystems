package de.rogallab.mobile.ui.cars.list.comp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.images.ImageRenderer

@Composable
fun CarCard(
   displayName: String,
   sellerFullName: String?,
   imagePath: String?,
   modifier: Modifier = Modifier,
) {
   val tag = "<-CarCard"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   Card(
      modifier = modifier
         .height(80.dp)
         .fillMaxWidth(),
      shape = RoundedCornerShape(percent = 10),
   ) {
      Row(
         modifier = Modifier
            .padding(all = 4.dp)
            .fillMaxSize(),
         verticalAlignment = Alignment.CenterVertically,
      ) {
         ImageRenderer(
            modifier = Modifier.weight(0.35f),
            imageVector = Icons.Default.DirectionsCar,
            imagePath = imagePath,
            contentDescription = displayName,
         )

         Column(
            modifier = Modifier
               .weight(0.65f)
               .padding(start = 8.dp),
         ) {
            Text(
               text = displayName,
               style = MaterialTheme.typography.bodyLarge,
            )
            sellerFullName?.let { value ->
               Text(
                  text = value,
                  style = MaterialTheme.typography.bodySmall,
               )
            }
         }
      }
   }
}
