package de.rogallab.mobile.ui.navigation

import android.app.Application
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TopLevelKeyTest {

   @Test fun tabsAreOrdered_andNewsIsTheStartTab() {
      assertEquals(listOf(NewsKey, ArticlesKey), topLevelKeys)
      assertEquals(NewsKey, topLevelKeys.first())
   }

   @Test fun everyTabHasItsOwnLabel_andDistinctSelectedAndUnselectedIcons() {
      assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         assertNotEquals("$key icons", key.selectedIcon, key.unselectedIcon)
      }
   }

   @Test fun indexRoundTripMatchesSavedSelection() {
      // AppNavigation saves the selected tab as index in topLevelKeys.
      topLevelKeys.forEachIndexed { index, key ->
         assertEquals(index, topLevelKeys.indexOf(key))
         assertSame(key, topLevelKeys[index])
      }
   }

   @Test fun topLevelKeysSerializeWithoutUiData_andRestoreToTheSameObject() {
      val json = Json.encodeToString(NewsKey.serializer(), NewsKey)
      // Icons and labels are getters without backing fields: nothing is serialized.
      assertEquals("{}", json)
      assertSame(NewsKey, Json.decodeFromString(NewsKey.serializer(), json))
      assertSame(ArticlesKey, Json.decodeFromString(ArticlesKey.serializer(), "{}"))
   }
}

/*
 * Didaktik und Lernziele
 *
 * TopLevelKeys sind Navigationsziele und Beschreibung der BottomNavigation zugleich.
 * Der Test sichert Reihenfolge, Start-Tab, eindeutige Texte und Icons.
 * Serialisierung: Top-Level-Keys bleiben leer und werden zum selben Objekt.
 * ArticleKey wird in NavigationKeysTest geprüft.
 */
