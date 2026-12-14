package de.rogallab.mobile.shared.ui.common

import android.net.Uri
import java.io.File

/**
 * Erzeugt ein Coil-Modell für Content-URIs, Datei-URIs,
 * HTTP(S)-URLs oder lokale Pfade. Web-URLs bleiben Strings.
 * URIs und Pfade werden in Uri beziehungsweise File umgewandelt.
 */
fun String.toImageModel(): Any =
   when {
      startsWith("content://") ||
         startsWith("file://") -> Uri.parse(this)

      startsWith("http://") ||
         startsWith("https://") -> this

      else -> File(this)
   }
