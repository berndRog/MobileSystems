package de.rogallab.mobile.ui.layout

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R

@Composable
fun ExampleBackgroundImage() {
   Box(modifier = Modifier.fillMaxSize()) {
      Image(
         painter = painterResource(R.drawable.parrot4),
         contentDescription = null,
         modifier = Modifier.fillMaxSize().alpha(0.65f),
         contentScale = ContentScale.Crop,
      )
      Scaffold(
         modifier = Modifier.fillMaxSize(),
         containerColor = Color.Transparent,
      ) { innerPadding ->
         Surface(
            modifier = Modifier.padding(innerPadding).padding(16.dp),
            color = MaterialTheme.colorScheme.surface,
         ) {
            Text(text = "Ein Bild als Hintergrund", modifier = Modifier.padding(12.dp))
         }
      }
   }
}
