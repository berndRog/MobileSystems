package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.ui.navigation.comp.AppBottomNavigation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * App-independent: uses only topLevelKeys. Identical in every project.
 * With a single tab, home and other are the same key; the tests still hold.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppBottomNavigationTest {

   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()
   private fun label(key: TopLevelKey) = context.getString(key.labelRes)

   @Test fun rendersOneItemPerTopLevelKey() {
      compose.setContent { AppBottomNavigation(home) {} }

      compose.onNodeWithTag("bottomNavigationBar").assertExists()
      topLevelKeys.forEach { compose.onNodeWithText(label(it)).assertExists() }
   }

   @Test fun marksOnlyTheSelectedKeyAsSelected() {
      compose.setContent { AppBottomNavigation(other) {} }

      compose.onNodeWithText(label(other)).assertIsSelected()
      topLevelKeys.filter { it != other }.forEach {
         compose.onNodeWithText(label(it)).assertIsNotSelected()
      }
   }

   @Test fun clickReportsTheClickedKey_withoutChangingSelectionItself() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent { AppBottomNavigation(home) { clicks += it } }

      compose.onNodeWithText(label(other)).performClick()
      // v2 rule (StandardTestDispatcher): let queued work run before plain assertions.
      compose.waitForIdle()

      assertEquals(listOf(other), clicks)
      // Stateless: selection only changes when AppNavigation passes a new key.
      compose.onNodeWithText(label(home)).assertIsSelected()
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppBottomNavigation ist zustandslos: Sie zeigt die übergebene Auswahl an
 * und meldet Klicks nur über den Callback. Die Einträge entstehen aus topLevelKeys.
 * Die v2-ComposeRule reiht Arbeit ein (StandardTestDispatcher). onNode-Assertions
 * warten selbst auf Idle; vor normalen JUnit-Assertions steht waitForIdle().
 */
