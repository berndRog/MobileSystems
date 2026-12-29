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

   // Android erstellt die Activity.
   // Bundle kann gesicherten Zustand enthalten.
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)
      if (savedInstanceState == null)
         Alog.i(_tag, "onCreate() Bundle == null")
      else
         Alog.i(_tag, "onCreate() Bundle != null")
   }

   // Android startet die zuvor gestoppte Activity erneut.
   override fun onRestart() {
      super.onRestart()
      Alog.i(_tag, "onRestart()")
   }

   // Activity wird sichtbar.
   override fun onStart() {
      super.onStart()
      Alog.i(_tag, "onStart()")
   }

   // Activity ist sichtbar und bedienbar.
   override fun onResume() {
      super.onResume()
      Alog.i(_tag, "onResume()")
   }

   // Activity ist nicht bedienbar, kann aber noch sichtbar sein.
   override fun onPause() {
      Alog.i(_tag, "onPause()")
      super.onPause()
   }

   // Activity ist nicht mehr sichtbar.
   override fun onStop() {
      Alog.i(_tag, "onStop()")
      super.onStop()
   }

   // Android baut die Activity ab.
   override fun onDestroy() {
      Alog.i(_tag, "onDestroy()")
      super.onDestroy()
   }

   // Android gibt der Activity Gelegenheit, den Zustand für
   // eine spätere Wiederherstellung zu sichern.
   override fun onSaveInstanceState(outState: Bundle) {
      super.onSaveInstanceState(outState)
      Alog.i(_tag, "onSaveInstanceState()")
   }

   // Android lädt beim Starten den gespeicherten Zustand.
   override fun onRestoreInstanceState(savedInstanceState: Bundle) {
      super.onRestoreInstanceState(savedInstanceState)
      Alog.i(_tag, "onRestoreInstanceState()")
   }

   override fun onWindowFocusChanged(hasFocus: Boolean) {
      Alog.i(_tag, "onWindowFocusChanged() $hasFocus")
      super.onWindowFocusChanged(hasFocus)
   }
}