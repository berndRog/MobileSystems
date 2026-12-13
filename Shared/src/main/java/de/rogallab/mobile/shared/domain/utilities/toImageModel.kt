package de.rogallab.mobile.shared.domain.utilities

import android.net.Uri
import java.io.File

// Erzeugt ein Coil-Modell für private Pfade und Uri-basierte Bildreferenzen.
fun String.toImageModel(): Any =
   when {
      startsWith("content://") ||
         startsWith("file://") -> Uri.parse(this)

      else -> File(this)
   }
