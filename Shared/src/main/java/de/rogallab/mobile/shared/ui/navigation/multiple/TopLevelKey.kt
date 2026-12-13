package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

// Jede Top-Level-Destination besitzt einen Backstack und beschreibt ein Bottom-Bar-Element.
// Die Anwendung definiert die konkreten Destinationen und ihre Reihenfolge;
// der erste Key ist der Start-Tab (Home).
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
