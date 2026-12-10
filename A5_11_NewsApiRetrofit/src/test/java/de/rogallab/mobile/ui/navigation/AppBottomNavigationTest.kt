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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppBottomNavigationTest {

   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<Application>()
   private fun label(key: TopLevelKey) = context.getString(key.labelRes)

   @Test fun rendersOneItemPerTopLevelKey() {
      compose.setContent { AppBottomNavigation(NewsKey) {} }

      compose.onNodeWithTag("newsBottomNavigation").assertExists()
      topLevelKeys.forEach { compose.onNodeWithText(label(it)).assertExists() }
   }

   @Test fun marksOnlyTheSelectedKeyAsSelected() {
      compose.setContent { AppBottomNavigation(ArticlesKey) {} }

      compose.onNodeWithText(label(ArticlesKey)).assertIsSelected()
      compose.onNodeWithText(label(NewsKey)).assertIsNotSelected()
   }

   @Test fun clickReportsTheClickedKey_withoutChangingSelectionItself() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent { AppBottomNavigation(NewsKey) { clicks += it } }

      compose.onNodeWithText(label(ArticlesKey)).performClick()
      // v2 rule (StandardTestDispatcher): let queued work run before plain assertions.
      compose.waitForIdle()

      assertEquals(listOf<TopLevelKey>(ArticlesKey), clicks)
      // Stateless: selection only changes when AppNavigation passes a new key.
      compose.onNodeWithText(label(NewsKey)).assertIsSelected()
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