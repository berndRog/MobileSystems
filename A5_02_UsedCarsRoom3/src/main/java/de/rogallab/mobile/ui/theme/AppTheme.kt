package de.rogallab.mobile.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext


@Composable
fun AppTheme(
   darkTheme: Boolean = isSystemInDarkTheme(),
   // Dynamic Color steht ab Android 12 zur Verfügung.
   dynamicColor: Boolean = true,
   content: @Composable () -> Unit
) {
   val colorScheme = when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
         val context = LocalContext.current
         if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> darkColorScheme()//DarkColorScheme
      else -> lightColorScheme()// LightColorScheme
   }

   MaterialTheme(
      colorScheme = colorScheme,
      //typography = Typography,
      content = content
   )
}