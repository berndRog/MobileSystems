package de.rogallab.mobile.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExampleColumn(
   modifier: Modifier = Modifier
) {
   Column(modifier = modifier.fillMaxHeight()) {
      Text(
         modifier = Modifier
            .padding(vertical = 16.dp),
         text = "Column with three boxes",
         fontSize = 24.sp,
         fontWeight = FontWeight.Bold,
      )

      // Box wird benutzt um ein farbiges Rechteck zu erzeugen
      Box(modifier = Modifier
         // Über testTag findet der Compose-Test die Box.
         .testTag("redBox")
         .size(80.dp, 160.dp)
         .background(Color.Red)
      )
      Box(modifier = Modifier
         .testTag("greenBox")
         .fillMaxWidth(fraction = 1f)
         // weight erhält die Höhe, die nach den festen Boxen
         // übrig bleibt.
         .weight(1f)
         .background(Color.Green)
      )
      Box(modifier = Modifier
         .testTag("blueBox")
         .size(40.dp, 240.dp)
         .background(Color.Blue)
      )
   }
}

/*
 * Didaktik
 * Eine Column ordnet ihre Kinder untereinander an. Zuerst misst sie die Kinder
 * mit fester Größe. Den restlichen Platz verteilt sie danach über weight.
 * weight funktioniert deshalb nur, wenn die Column eine begrenzte Höhe hat.
 *
 * Der Modifier legt Größe, Abstand und Aussehen fest. Compose wendet seine
 * Teile der Reihe nach an. Die Reihenfolge zählt deshalb.
 *
 * Lernziele
 * - Sie können Elemente mit Column, size und weight untereinander anordnen.
 * - Sie können erklären, warum die Reihenfolge der Modifier zählt.
 */
