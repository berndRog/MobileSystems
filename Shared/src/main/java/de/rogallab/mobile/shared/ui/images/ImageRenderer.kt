package de.rogallab.mobile.shared.ui.images

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import de.rogallab.mobile.shared.ui.common.toImageModel

/**
 * Lädt ein Bild über Coil. Ist [imagePath] leer oder fehlt er, zeigt das
 * Composable das übergebene Platzhaltersymbol.
 */
@Composable
fun ImageRenderer(
   modifier: Modifier = Modifier,
   imageVector: ImageVector,
   imagePath: String?,
   contentDescription: String? = null,
) {

   Surface(
      modifier = modifier,
      shape = RoundedCornerShape(10.dp)
   ) {
      if (imagePath.isNullOrBlank()) {
         Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Icon(
               imageVector = imageVector,
               contentDescription = contentDescription,
               modifier = Modifier.fillMaxSize(),
            )
         }
      } else {
         AsyncImage(
            model = imagePath.toImageModel(),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            alignment = Alignment.TopCenter,
            contentScale = ContentScale.Fit,
         )
      }
   }
}