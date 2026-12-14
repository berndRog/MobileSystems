package de.rogallab.mobile.shared.ui.navigation.multiple

import android.app.Application
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

// Der Test verwendet nur die in Shared definierten TestKeys.
@RunWith(AndroidJUnit4::class)
class AppBottomNavigationTest {

   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()
   private fun label(key: TopLevelKey) = context.getString(key.labelRes)

   @Test fun rendersOneItemPerTopLevelKey() {
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = home) {} }

      compose.onNodeWithTag("bottomNavigationBar").assertExists()
      topLevelKeys.forEach { compose.onNodeWithText(label(it)).assertExists() }
   }

   @Test fun marksOnlyTheSelectedKeyAsSelected() {
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = other) {} }

      compose.onNodeWithText(label(other)).assertIsSelected()
      topLevelKeys.filter { it != other }.forEach {
         compose.onNodeWithText(label(it)).assertIsNotSelected()
      }
   }

   @Test fun clickReportsTheClickedKey_withoutChangingSelectionItself() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = home) { clicks += it } }

      compose.onNodeWithText(label(other)).performClick()
      // waitForIdle wartet auf die eingeplante Arbeit,
      // bevor die JUnit-Assertion die Klickliste liest.
      compose.waitForIdle()

      assertEquals(listOf(other), clicks)
      // Die Auswahl wechselt erst, wenn der Aufrufer
      // einen anderen Key übergibt.
      compose.onNodeWithText(label(home)).assertIsSelected()
   }
   @Test fun configuredOrderIsRendered_andReselectOnlyReportsTheExistingKey() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent {
         androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
         ) {
            AppBottomNavigation(
               topLevelKeys = topLevelKeys,
               selectedTopLevel = home,
               onTopLevelSelected = { clicks += it },
            )
         }
      }
      val positions = topLevelKeys.map {
         compose.onNodeWithText(label(it)).fetchSemanticsNode().boundsInRoot.left
      }
      assertEquals(positions.sorted(), positions)
      compose.onNodeWithText(label(home)).performClick()
      compose.waitForIdle()
      assertEquals(listOf(home), clicks)
      compose.onNodeWithText(label(home)).assertIsSelected()
   }

}

/*
 * Didaktik und Lernziele
 *
 * AppBottomNavigation ist zustandslos: Sie zeigt die übergebene Auswahl an und
 * meldet Klicks nur über den Callback. Die Einträge entstehen aus topLevelKeys.
 * Die v2-ComposeRule plant Arbeit über den StandardTestDispatcher ein.
 * onNode-Assertions warten auf Idle. Vor JUnit-Assertions synchronisiert
 * waitForIdle() die ausstehende Compose-Arbeit.
 */
