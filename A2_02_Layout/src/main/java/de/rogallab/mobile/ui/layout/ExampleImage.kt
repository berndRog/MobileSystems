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
      Image(
         painter = painterResource(R.drawable.parrot4),
         contentDescription = "Papagei",
         modifier = Modifier.weight(1f).aspectRatio(1f),
         contentScale = ContentScale.Crop,
      )
      Image(
         painter = painterResource(R.drawable.cow),
         contentDescription = "Kuh",
         modifier = Modifier.weight(1f).aspectRatio(1f),
         contentScale = ContentScale.Fit,
      )
   }
}
