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

/**
 * Wählt System-Hell-/Dunkeldarstellung und optionale dynamische Farben ab Android 12.
 * Das aktive MaterialTheme verwendet die Standardtypografie; die Alternativen in Type.kt
 * sind nicht mit diesem Theme verbunden.
 */
@Composable
fun AppTheme(
   darkTheme: Boolean = isSystemInDarkTheme(),
   // Dynamic Color ist ab Android 12 verfügbar.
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
 * Didaktik und Lernziele
 *
 * Das Theme stellt Material-3-Farben für den Compose-Unterbaum bereit.
 * Dynamic Color nutzt unterstützte Systemfarben; sonst gelten die statischen
 * hellen oder dunklen Farbschemata. Diese Auswahl verändert keinen Feature-State.
 */
