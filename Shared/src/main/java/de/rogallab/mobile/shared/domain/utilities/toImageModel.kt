package de.rogallab.mobile.shared.domain.utilities

import android.net.Uri
import java.io.File

/**
 * Wandelt Content- und Datei-URIs in ein Uri-Modell für Coil um. Alle anderen
 * Werte werden als lokale Dateipfade behandelt.
 */
fun String.toImageModel(): Any =
   when {
      startsWith("content://") ||
         startsWith("file://") -> Uri.parse(this)

      else -> File(this)
   }
