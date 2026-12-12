package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.ui.navigation.comp.AppBottomNavigation
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.rules.RuleChain
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App-independent: uses only topLevelKeys. Identical in every project. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class AppBottomNavigationTest {

   // Keep Main and Compose effects on the same scheduler, as in the Paging integration tests.
   private val dispatcher = UnconfinedTestDispatcher()
   private val compose = createComposeRule(ComposeUiTestConfig(effectContext = dispatcher))
   @get:Rule val rules: RuleChain = RuleChain
      .outerRule(MainDispatcherRule(dispatcher))
      .around(compose)

   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()
   private fun label(key: TopLevelKey) = context.getString(key.labelRes)

   @Test fun rendersOneItemPerTopLevelKey() {
      compose.setContent { AppBottomNavigation(selectedTopLevel = home) {} }

      compose.onNodeWithTag("bottomNavigationBar").assertExists()
      topLevelKeys.forEach { compose.onNodeWithText(label(it)).assertExists() }
   }

   @Test fun marksOnlyTheSelectedKeyAsSelected() {
      compose.setContent { AppBottomNavigation(selectedTopLevel = other) {} }

      compose.onNodeWithText(label(other)).assertIsSelected()
      topLevelKeys.filter { it != other }.forEach {
         compose.onNodeWithText(label(it)).assertIsNotSelected()
      }
   }

   @Test fun clickReportsTheClickedKey_withoutChangingSelectionItself() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent { AppBottomNavigation(selectedTopLevel = home) { clicks += it } }

      compose.onNodeWithText(label(other)).performClick()
      // Complete queued UI work before plain JUnit assertions.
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
 * MainDispatcherRule und Compose-Effects verwenden denselben Scheduler wie die
 * Paging-Integrationstests. onNode-Assertions warten auf Idle; vor normalen
 * JUnit-Assertions steht waitForIdle().
 */
