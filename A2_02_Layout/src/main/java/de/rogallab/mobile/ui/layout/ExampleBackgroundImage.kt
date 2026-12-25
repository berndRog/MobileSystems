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
      // Das Bild liegt unten in der Box. alpha regelt die Deckkraft:
      // 1.0f zeigt das Bild voll, kleinere Werte machen es heller.
      Image(
         painter = painterResource(R.drawable.parrot4),
         contentDescription = null,
         modifier = Modifier.fillMaxSize().alpha(1.0f),
         contentScale = ContentScale.Crop,
      )

      // Der Scaffold ist durchsichtig. Er liefert nur die Abstände zu den
      // Systemleisten.
      Scaffold(
         modifier = Modifier.fillMaxSize(),
         containerColor = Color.Transparent,
      ) { innerPadding ->
         // Die Surface hebt den Text vom Bild ab.
         Surface(
            modifier = Modifier.padding(innerPadding).padding(16.dp),
            color = MaterialTheme.colorScheme.surface,
         ) {
            Text(text = "Ein Bild als Hintergrund", modifier = Modifier.padding(12.dp))
         }
      }
   }
}

/*
 * Didaktik
 * Ein Hintergrundbild ist eine Box mit zwei Ebenen. Unten liegt das Bild,
 * darüber der eigentliche Inhalt. Das Bild ist nur Schmuck. contentDescription
 * ist deshalb null, und der Screenreader überspringt es.
 *
 * Lernziele
 * - Sie können ein Bild als Hintergrund unter einen Inhalt legen.
 */
