package de.rogallab.mobile.ui.navigation

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App-independent: uses only topLevelKeys. Identical in every project. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TopLevelKeyTest {

   @Test fun thereIsAtLeastOneTab_andAllTabsAreDistinct() {
      // A single tab (A5_10) is valid: it is the start tab and needs no bottom bar.
      assertTrue(topLevelKeys.isNotEmpty())
      assertEquals(topLevelKeys.size, topLevelKeys.toSet().size)
   }

   @Test fun everyTabHasItsOwnLabel_andDistinctSelectedAndUnselectedIcons() {
      assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         assertNotEquals("$key icons", key.selectedIcon, key.unselectedIcon)
      }
   }

   @Test fun indexRoundTripMatchesSavedSelection() {
      // AppNavigationState saves the selected tab as index in topLevelKeys.
      topLevelKeys.forEachIndexed { index, key ->
         assertEquals(index, topLevelKeys.indexOf(key))
         assertSame(key, topLevelKeys[index])
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * TopLevelKeys sind Navigationsziele und Beschreibung der BottomNavigation zugleich.
 * Der Test sichert eindeutige Tabs, Texte und Icons sowie die Speicherung als Index.
 * Reihenfolge und Serialisierung der konkreten Keys prüft NavigationKeysTest.
 */
