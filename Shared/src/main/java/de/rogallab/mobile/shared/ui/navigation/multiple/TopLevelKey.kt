package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

/**
 * Markiert den Root Entry eines Backstacks und liefert Icon und Beschriftung
 * für die BottomNavigation. Die Anwendung definiert und serialisiert
 * ihre konkreten Keys.
 */
interface TopLevelKey : NavKey {
   val icon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik
 * Shared kennt nur das Interface TopLevelKey. Die konkreten Keys und ihre
 * Ressourcen liegen in der App. Das Interface bündelt, was Navigation und
 * Tabs brauchen. Shared legt so keine konkreten Ziele fest.
 *
 * Lernziele
 * - Sie können mit einem Interface Shared von der App trennen.
 */
