package de.rogallab.mobile.shared.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * ComponentActivity, die Lifecycle-Callbacks und Änderungen
 * des Fensterfokus für Lehrbeispiele protokolliert.
 * Die Android-Basisimplementierung bleibt beteiligt.
 */
open class BaseActivity(
   private val _tag: String
) : ComponentActivity() {

   // Activity entsteht; Bundle kann gesicherten Zustand enthalten
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)
      if (savedInstanceState == null)
         Alog.i(_tag, "onCreate() Bundle == null")
      else
         Alog.i(_tag, "onCreate() Bundle != null")
   }

   // gestoppte Activity startet erneut
   override fun onRestart() {
      super.onRestart()
      Alog.i(_tag, "onRestart()")
   }

   // Activity wird sichtbar
   override fun onStart() {
      super.onStart()
      Alog.i(_tag, "onStart()")
   }

   // sichtbar und bedienbar
   override fun onResume() {
      super.onResume()
      Alog.i(_tag, "onResume()")
   }

   // nicht bedienbar, evtl. noch sichtbar
   override fun onPause() {
      Alog.i(_tag, "onPause()")
      super.onPause()
   }

   // nicht mehr sichtbar
   override fun onStop() {
      Alog.i(_tag, "onStop()")
      super.onStop()
   }

   // Activity wird abgebaut
   override fun onDestroy() {
      Alog.i(_tag, "onDestroy()")
      super.onDestroy()
   }

   // Zustand für spätere Wiederherstellung sichern
   override fun onSaveInstanceState(outState: Bundle) {
      super.onSaveInstanceState(outState)
      Alog.i(_tag, "onSaveInstanceState()")
   }

   // gespeicherten Zustand laden
   override fun onRestoreInstanceState(savedInstanceState: Bundle) {
      super.onRestoreInstanceState(savedInstanceState)
      Alog.i(_tag, "onRestoreInstanceState()")
   }

   override fun onWindowFocusChanged(hasFocus: Boolean) {
      Alog.i(_tag, "onWindowFocusChanged() $hasFocus")
      super.onWindowFocusChanged(hasFocus)
   }
}