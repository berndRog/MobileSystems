package de.rogallab.mobile.shared.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Einen Key als aktuelle Destination anhängen; der EntryProvider erzeugt ihre UI.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Der Backstack speichert Destinations-Keys statt Screens oder Domain-Objekte.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Die aktuelle Destination entfernen und die Root-Destination erhalten.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Die Rückkehr zum vorherigen Key darf niemals die Root-Destination entfernen.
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

// Eine Navigationsoperation und den vollständigen aktuellen Backstack protokollieren.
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
