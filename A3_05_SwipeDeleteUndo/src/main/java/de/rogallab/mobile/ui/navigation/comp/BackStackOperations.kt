package de.rogallab.mobile.ui.navigation.comp

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Eine Destination an den üblichen Navigation-3-Backstack anhängen.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Am Listenende einfügen, damit die Destination aktuell wird.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Die aktuelle Destination entfernen und die Root-Destination erhalten.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Die letzte Destination entfernen, damit die vorherige zur aktuellen wird.
      val removedDestination = backStack.removeLastOrNull()
      logNavigationOperation("pop", removedDestination, backStack)
   } else {
      logNavigationOperation(
         "pop ignored - root remains", backStack.lastOrNull(), backStack)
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
