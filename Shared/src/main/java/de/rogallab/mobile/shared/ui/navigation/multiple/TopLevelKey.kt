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
 * Didaktik und Lernziele
 *
 * Shared arbeitet gegen TopLevelKey. Konkrete Keys und Ressourcen bleiben im
 * Anwendungsmodul. Das Interface bündelt dadurch die nötigen Angaben für
 * Navigation und Tab-Darstellung, ohne konkrete Ziele in Shared festzulegen.
 */
