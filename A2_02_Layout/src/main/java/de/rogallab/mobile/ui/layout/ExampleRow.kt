package de.rogallab.mobile.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExampleRow(
   modifier: Modifier = Modifier
) {
   Column(modifier = modifier) {
      Text(
         modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
         text = "Rows with 1 - 3 boxes",
         fontSize = 24.sp,
         fontWeight = FontWeight.Normal,
      )

      Row {
         // fillMaxWidth(0.9f) nimmt 90 Prozent der verfügbaren Breite.
         Box(modifier = Modifier
            .fillMaxWidth(fraction = 0.9f)
            .height(120.dp)
            .background(Color.Red)
         )
      }

      Row(modifier = Modifier.padding(top = 16.dp)) {
         Box(modifier = Modifier
            .size(80.dp, 120.dp)
            .background(Color.Red)
         )
         Box(modifier = Modifier
            .size(width = 80.dp, height = 160.dp)
            .background(Color.Green)
         )
         Box(modifier = Modifier
            .width(120.dp)
            // fillMaxHeight bezieht sich auf die Höhe, die die Row höchstens
            // zulässt. Das ist der Rest des Bildschirms, nicht die Höhe der
            // Nachbarn.
            .fillMaxHeight(0.20f)
            .background(Color.Blue)
         )
      }

      Row(modifier = Modifier.padding(top = 16.dp)) {
         Box(modifier = Modifier
            .size(80.dp, 120.dp)
            .background(Color.Red)
         )
         Box(modifier = Modifier
            .height( 160.dp)
            .weight(1f)       // nimmt die Breite, die rot und blau übrig lassen
            .background(Color.Green)
         )
         Box(modifier = Modifier
            .width(120.dp)
            .fillMaxHeight(0.25f)
            .background(Color.Blue)
         )
      }

      Row(modifier = Modifier.padding(top = 16.dp)) {
         Box(modifier = Modifier
            .height( 120.dp)
            .weight(1f)
            .background(Color.Red)
         )
         Box(modifier = Modifier
            .height( 160.dp)
            .weight(1f) // drei gleiche Anteile an der Breite
            .background(Color.Green)
         )
         Box(modifier = Modifier
            .fillMaxHeight(0.25f)
            .weight(1f)
            .background(Color.Blue)
         )
      }
   }
}

/*
 * Didaktik
 * Eine Row ordnet ihre Kinder nebeneinander an. Feste Breiten misst sie
 * zuerst. Den restlichen Platz erhalten die Kinder mit weight. Gleiche
 * Gewichte bedeuten gleiche Anteile.
 *
 * Die Row ist so hoch wie ihr höchstes Kind. Die Kinder werden nicht
 * automatisch gleich hoch.
 *
 * Lernziele
 * - Sie können feste Breiten, Anteile mit fraction und weight in einer Row
 *   vergleichen.
 */
