package de.rogallab.mobile.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

/**
 * A top-level destination: root of its own back stack and one item in the bottom bar.
 * The concrete keys and their order (topLevelKeys) are defined per app in NavigationKeys.kt;
 * the first key is the start tab (home).
 */
sealed interface TopLevelKey : NavKey {
   val selectedIcon: ImageVector
   val unselectedIcon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik und Lernziele
 *
 * Top-Level-Ziele sind eigene NavKeys. Sie sind Wurzel ihres Backstacks und
 * beschreiben zugleich ihren Eintrag in der BottomNavigation (Icons, Text).
 * Ein neuer Tab erfordert nur einen neuen Key und einen Eintrag in topLevelKeys.
 * Diese Datei ist in allen Projekten identisch; die konkreten Keys nicht.
 */
