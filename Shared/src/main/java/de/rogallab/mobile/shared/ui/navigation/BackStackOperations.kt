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
 * Didaktik und Lernziele
 *
 * Navigation 3 verwendet eine veränderbare Liste von NavKeys als Backstack.
 * Diese Funktionen kapseln Hinzufügen, Entfernen und Protokollieren.
 * Fachliches Save oder Cancel muss vor dem angeforderten Pop verarbeitet sein;
 * die Backstack-Funktionen führen keine Persistenz oder Bildbereinigung aus.
 */
