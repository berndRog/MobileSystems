package de.rogallab.mobile.shared.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Der angehängte NavKey wird zum aktuellen Ziel.
// Dessen UI liefert der EntryProvider.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Der Backstack enthält nur NavKeys. UI und fachliche Daten
   // bleiben außerhalb der Liste.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Entfernt das aktuelle Ziel, sofern es über dem Root Entry liegt.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Der Root Entry muss beim Zurücknavigieren erhalten bleiben.
      val removedDestination = backStack.removeLastOrNull()
      logNavigationOperation("pop", removedDestination, backStack)
   } else {
      logNavigationOperation(
         "pop ignored - root remains",
         backStack.lastOrNull(),
         backStack,
      )
   }
}

// Protokolliert die Operation und den gesamten aktuellen Backstack.
internal fun logNavigationOperation(
   operation: String,
   destination: NavKey?,
   backStack: List<NavKey>,
) {
   val destinationText = destination?.toString() ?: "none"
   val stackText = backStack.joinToString(
      separator = " -> ",
      prefix = "[",
      postfix = "]",
   )

   Alog.d(
      TAG,
      "$operation: $destinationText | stack(${backStack.size}) = $stackText",
   )
}

/*
 * Didaktik
 * Navigation 3 nutzt als Backstack eine veränderbare Liste von NavKeys.
 * Diese Funktionen fügen Keys hinzu, entfernen sie und schreiben ein Log.
 *
 * Sie speichern nichts und räumen keine Bilder auf. Das Feature erledigt
 * Speichern oder Verwerfen, bevor es den Pop anfordert.
 *
 * Lernziele
 * - Sie können einen Backstack als Liste von NavKeys verändern.
 * - Sie können begründen, warum ein Pop keine Persistenz auslöst.
 */
