package de.rogallab.mobile.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme: ColorScheme = lightColorScheme()
private val DarkColorScheme: ColorScheme = darkColorScheme()

@Composable
fun AppTheme(
   darkTheme: Boolean = isSystemInDarkTheme(),
   // Dynamic Color gibt es erst ab Android 12.
   dynamicColor: Boolean = true,
   content: @Composable () -> Unit
) {
   val colorScheme = when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
         val context = LocalContext.current
         if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
   }

   MaterialTheme(
      colorScheme = colorScheme,
      //typography = AppTypography,
      content = content
   )
}

/*
 * Didaktik
 * Ein Theme legt Farben und Textstile an einer Stelle fest. Die Composables
 * fragen sie über MaterialTheme ab. Feste Farbwerte im Screen sind dadurch
 * selten nötig.
 *
 * Material 3 benennt Farben nach ihrer Aufgabe, zum Beispiel surface oder
 * secondary. Welche Farbe dahinter steht, entscheidet das ColorScheme. So passt
 * derselbe Screen zum hellen und zum dunklen Modus.
 *
 * Mit Dynamic Color leitet Android die Farben aus dem Hintergrundbild ab. Auf
 * älteren Geräten gilt eines der beiden festen Farbschemata.
 *
 * Lernziele
 * - Sie können Farben und Textstile über MaterialTheme abfragen.
 * - Sie können erklären, wie AppTheme das passende ColorScheme auswählt.
 */
