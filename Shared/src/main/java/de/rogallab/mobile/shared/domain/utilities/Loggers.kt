package de.rogallab.mobile.shared.domain.utilities

import android.util.Log

/**
 * Gemeinsamer Logger mit umschaltbarer Ausgabe über Android Log
 * oder Standardausgabe. Die Einstellungen gelten pro Prozess.
 * Lokale JVM-Tests können die Standardausgabe wählen.
 */
object Alog {
   private const val TAG = "Alog"

   private const val DEFAULT_USE_ANDROID_LOG = true
   private const val DEFAULT_IS_VERBOSE = true
   private const val DEFAULT_IS_DEBUG = true
   private const val DEFAULT_IS_INFO = true
   private const val DEFAULT_IS_COMP = true

   private var _useAndroidLog = DEFAULT_USE_ANDROID_LOG
   private var _isVerbose = DEFAULT_IS_VERBOSE
   private var _isDebug = DEFAULT_IS_DEBUG
   private var _isInfo = DEFAULT_IS_INFO
   private var _isComp = DEFAULT_IS_COMP

   /**
    * Ändert die übergebenen Einstellungen. Ein `null`-Wert behält
    * die bisherige Einstellung bei.
    */
   fun set(
      useAndroidLog: Boolean? = null,
      isVerbose: Boolean? = null,
      isDebug: Boolean? = null,
      isInfo: Boolean? = null,
      isComp: Boolean? = null,
   ) {
      _useAndroidLog = useAndroidLog ?: _useAndroidLog
      _isVerbose = isVerbose ?: _isVerbose
      _isDebug = isDebug ?: _isDebug
      _isInfo = isInfo ?: _isInfo
      _isComp = isComp ?: _isComp
   }

   // Stellt die Voreinstellungen für den Android-Betrieb wieder her.
   fun reset() {
      _useAndroidLog = DEFAULT_USE_ANDROID_LOG
      _isVerbose = DEFAULT_IS_VERBOSE
      _isDebug = DEFAULT_IS_DEBUG
      _isInfo = DEFAULT_IS_INFO
      _isComp = DEFAULT_IS_COMP
   }

   /**
    * Deaktiviert die optionalen Logstufen. Fehlerausgaben bleiben aktiv.
    */
   fun disable() {
      _isVerbose = false
      _isDebug = false
      _isInfo = false
      _isComp = false
   }

   fun v(
      tag: String = TAG,
      message: String = "",
   ) {
      if (!_isVerbose) return
      if (_useAndroidLog)
         Log.v(tag, formatMessage(message))
      else
         println("V/$tag: ${formatMessage(message)}")
   }

   fun d(  // Debug-Stufe
      tag: String = TAG,
      message: String = "",
   ) {
      if (!_isDebug) return

      if (_useAndroidLog)
         Log.d(tag, formatMessage(message))
      else
         println("D/$tag: ${formatMessage(message)}")
   }

   fun i(  // Info-Stufe
      tag: String = TAG,
      message: String = "",
   ) {
      if (!_isInfo) return

      if (_useAndroidLog)
         Log.i(tag, formatMessage(message))
      else
         println("I/$tag: ${formatMessage(message)}")

   }

   fun c(  // Compose-Protokoll
      tag: String = TAG,
      message: String = "",
   ) {
      if (!_isComp) return

      if (_useAndroidLog)
         Log.v(tag, message)
      else
         println("C/$tag: $message")

   }

   fun e(  // Fehlerausgabe
      tag: String = TAG,
      message: String = "",
      throwable: Throwable? = null,
   ) {
      if (_useAndroidLog)
         Log.e(tag, formatMessage(message), throwable)
      else {
         println("E/$tag: ${formatMessage(message)}")
         throwable?.printStackTrace()
      }
   }

   private fun formatMessage(message: String): String =
      String.format(
         "%-110s %s",
         message,
         Thread.currentThread(),
      )
}
