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

   @Test fun thereAreAtLeastTwoDistinctTabs() {
      assertTrue(topLevelKeys.size >= 2)
      assertEquals(topLevelKeys.size, topLevelKeys.toSet().size)
   }

   @Test fun everyTabHasItsOwnLabel_andDistinctSelectedAndUnselectedIcons() {
      assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         assertNotEquals("$key icons", key.selectedIcon, key.unselectedIcon)
      }
   }

   @Test fun firstKeyDefinesTheStartDestination_andEveryKeyOwnsAStack() {
      val state = NavigationState(
         topLevelKeys.associateWith { mutableListOf<androidx.navigation3.runtime.NavKey>(it) },
         androidx.compose.runtime.mutableStateOf(topLevelKeys.last()),
      )
      assertSame(topLevelKeys.first(), state.startTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(topLevelKeys.last(), state.selectedTopLevel)
   }
}

/*
 * Didaktik und Lernziele
 *
 * TopLevelKeys sind Navigationsziele und Beschreibung der BottomNavigation zugleich.
 * Der Test sichert eindeutige Tabs, Texte und Icons sowie Startdestination und Stack-Zuordnung.
 * Reihenfolge und Serialisierung der konkreten Keys prüft NavigationKeysTest.
 */
