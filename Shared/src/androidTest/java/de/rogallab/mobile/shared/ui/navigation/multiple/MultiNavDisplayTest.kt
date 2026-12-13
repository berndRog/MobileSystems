package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.navigation3.runtime.NavEntry
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MultiNavDisplayTest {
   @get:Rule val compose = createComposeRule()

   @Test fun systemBackRevealsTheStartHistoryBeforePoppingItsVisit() {
      lateinit var state: MultiNavigationState
      lateinit var navigator: MultiNavigator
      compose.setContent {
         state = rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, SecondKey))
         navigator = remember(state) { MultiNavigator(state) }
         MultiNavDisplay(
            navState = state,
            onSystemBack = navigator::onSystemBack,
            animationDuration = 10,
            entryProviderFor = { owner ->
               { key -> NavEntry(key) { Text("$owner:$key") } }
            },
         )
      }
      val visit = DetailKey(id = "start-history")
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = visit))
         navigator.selectTab(SecondKey)
      }
      compose.onNodeWithText("$SecondKey:$SecondKey").assertIsDisplayed()
      Espresso.pressBack()
      compose.onNodeWithText("$FirstKey:$visit").assertIsDisplayed()
      compose.runOnIdle {
         assertSame(FirstKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, visit), state.backStack)
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
      }
      Espresso.pressBack()
      compose.onNodeWithText("$FirstKey:$FirstKey").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(listOf(FirstKey), state.backStack)
         assertFalse(navigator.onSystemBack())
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Test sendet System Back über Espresso. Am Root Entry des zweiten Tabs
 * wird der erhaltene Detail-Entry im Start-Backstack sichtbar. Erst der nächste
 * Back-Aufruf entfernt diesen Visit. Die Tests in NavigationEntriesTest prüfen
 * getrennt davon den Zustand der Decorators.
 */
