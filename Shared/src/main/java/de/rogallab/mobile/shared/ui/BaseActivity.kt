package de.rogallab.mobile.shared.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import de.rogallab.mobile.shared.domain.utilities.Alog

open class BaseActivity(
   private val _tag: String
) : ComponentActivity() {

   // Die Activity wird erstmals erstellt
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)
      if (savedInstanceState == null)
         Alog.i(_tag, "onCreate() Bundle == null")
      else
         Alog.i(_tag, "onCreate() Bundle != null")
   }

   // Die Activity wird neu gestartet
   override fun onRestart() {
      super.onRestart()
      Alog.i(_tag, "onRestart()")
   }

   // Die Activity ist sichtbar
   override fun onStart() {
      super.onStart()
      Alog.i(_tag, "onStart()")
   }

   // Die Activity interagiert mit dem Benutzer
   override fun onResume() {
      super.onResume()
      Alog.i(_tag, "onResume()")
   }

   // Der Benutzer verlässt die Activity
   override fun onPause() {
      Alog.i(_tag, "onPause()")
      super.onPause()
   }

   // Die Activity ist nicht mehr sichtbar
   override fun onStop() {
      Alog.i(_tag, "onStop()")
      super.onStop()
   }

   // Wird vor dem Zerstören der Activity aufgerufen.
   override fun onDestroy() {
      Alog.i(_tag, "onDestroy()")
      super.onDestroy()
   }

   // Instanzzustand speichern: Aufruf bei möglichem vorübergehendem Zerstören der Activity,
   override fun onSaveInstanceState(outState: Bundle) {
      super.onSaveInstanceState(outState)
      Alog.i(_tag, "onSaveInstanceState()")
   }

   override fun onRestoreInstanceState(savedInstanceState: Bundle) {
      super.onRestoreInstanceState(savedInstanceState)
      Alog.i(_tag, "onRestoreInstanceState()")
   }

   override fun onWindowFocusChanged(hasFocus: Boolean) {
      Alog.i(_tag, "onWindowFocusChanged() $hasFocus")
      super.onWindowFocusChanged(hasFocus)
   }
}