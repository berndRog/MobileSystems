package de.rogallab.mobile.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

// Each top-level destination owns a back stack and describes one bottom-bar item.
// NavigationKeys.kt defines the concrete destinations and their order;
// the first key is the start tab (home).
sealed interface TopLevelKey : NavKey {
   val icon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik und Lernziele
 *
 * Top-Level-Ziele sind eigene NavKeys. Sie sind Wurzel ihres Backstacks und
 * beschreiben zugleich ihren Eintrag in der BottomNavigation (Icon, Text).
 * Ein neuer Tab erfordert nur einen neuen Key und einen Eintrag in topLevelKeys.
 * Ein Icon pro Key genügt: NavigationBarItem hebt die Auswahl über selected hervor.
 */
