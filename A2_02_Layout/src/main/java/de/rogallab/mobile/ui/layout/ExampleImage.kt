package de.rogallab.mobile.ui.layout

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R

@Composable
fun ExampleImage(modifier: Modifier = Modifier) {
   Row(
      modifier = modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
   ) {
      // weight teilt die Breite. aspectRatio(1f) macht daraus ein Quadrat.
      Image(
         painter = painterResource(R.drawable.parrot4),
         contentDescription = "Papagei",
         modifier = Modifier.weight(1f).aspectRatio(1f),
         // Crop füllt das Quadrat und schneidet den Rest ab.
         contentScale = ContentScale.Crop,
      )
      Image(
         painter = painterResource(R.drawable.cow),
         contentDescription = "Kuh",
         modifier = Modifier.weight(1f).aspectRatio(1f),
         // Fit zeigt das ganze Bild. Es bleibt ein freier Rand.
         contentScale = ContentScale.Fit,
      )
   }
}

/*
 * Didaktik
 * Image zeigt ein Bild aus den Ressourcen der App. Selten passt das Bild genau
 * in seinen Platz. contentScale legt fest, wie es angepasst wird. Die beiden
 * Bilder zeigen den Unterschied nebeneinander.
 *
 * contentDescription liest der Screenreader vor. Ein Bild mit Inhalt braucht
 * deshalb einen Text.
 *
 * Lernziele
 * - Sie können ContentScale.Crop und ContentScale.Fit unterscheiden.
 * - Sie können ein Bild mit weight und aspectRatio einpassen.
 */
