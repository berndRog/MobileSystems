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

// The test uses only the TestKeys defined in Shared.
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
      // waitForIdle waits for the scheduled work
      // before the JUnit assertion reads the click list.
      compose.waitForIdle()

      assertEquals(listOf(other), clicks)
      // The selection changes only when the caller
      // passes a different key.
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
 * Test notes
 *
 * AppBottomNavigation is stateless. It shows the given selection and
 * reports clicks only through the callback. The items come from topLevelKeys.
 * The v2 ComposeRule schedules work on the StandardTestDispatcher.
 * onNode assertions wait for idle. Before JUnit assertions, waitForIdle()
 * synchronizes the pending Compose work.
 */
