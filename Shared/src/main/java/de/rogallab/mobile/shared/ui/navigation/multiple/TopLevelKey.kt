package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

// Each top-level destination owns a back stack and describes one bottom-bar item.
// The application defines the concrete destinations and their order;
// the first key is the start tab (home).
interface TopLevelKey : NavKey {
   val icon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik und Lernziele
 *
 * Top-Level-Ziele sind eigene NavKeys. Sie sind Wurzel ihres Backstacks und
 * beschreiben zugleich ihren Eintrag in der BottomNavigation (Icon, Text).
 * Konkrete Keys implementieren diese offene Schnittstelle im Anwendungsmodul.
 * Icon und Resource-ID bleiben bei der Anwendung; Shared kennt keine App-Ressourcen.
 * Ein Icon pro Key genügt: NavigationBarItem hebt die Auswahl über selected hervor.
 */
