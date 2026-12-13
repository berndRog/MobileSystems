package de.rogallab.mobile.shared.ui.common

import android.net.Uri
import java.io.File

// Erzeugt ein Coil-Modell für private Pfade, Uri-basierte und Web-Bildreferenzen.
fun String.toImageModel(): Any =
   when {
      startsWith("content://") ||
         startsWith("file://") -> Uri.parse(this)

      startsWith("http://") ||
         startsWith("https://") -> this

      else -> File(this)
   }
