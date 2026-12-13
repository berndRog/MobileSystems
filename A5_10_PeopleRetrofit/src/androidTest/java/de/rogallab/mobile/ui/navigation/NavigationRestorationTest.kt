package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()

   @Test fun productionFactoryRestoresThePeopleRoot() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         Text(state.backStack.last().toString())
      }
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         before = state
         assertEquals(listOf(PeopleKey), state.backStack)
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey), state.backStack)
         assertTrue(state.isActive(PeopleKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun productionFactoryRestoresEveryVisitIdentity_andRejectsOldOrCoveredCallbacks() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      lateinit var navigator: SingleNavigator
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         navigator = remember(state) { SingleNavigator(state) }
         Text(state.backStack.last().toString())
      }
      val old = PersonKey(personId = "same")
      val covered = PersonKey(personId = "same")
      val current = PersonKey(personId = "same")
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = old))
         assertTrue(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = covered))
         assertTrue(navigator.navigateTo(from = covered, destination = current))
         assertEquals(PopReason.SAVE, state.popReason)
         before = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertNotSame(covered, state.backStack[1])
         assertNotSame(current, state.backStack[2])
         assertEquals(covered.entryId, (state.backStack[1] as PersonKey).entryId)
         assertEquals(current.entryId, (state.backStack[2] as PersonKey).entryId)
         assertFalse(state.isActive(PeopleKey))
         assertFalse(state.isActive(covered))
         assertTrue(state.isActive(current))
         // PopReason ist flüchtiger Darstellungs-State, keine gespeicherte Navigationshistorie.
         assertEquals(PopReason.CANCEL, state.popReason)
         assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertFalse(navigator.navigateBack(from = covered, reason = PopReason.SAVE))
         assertFalse(navigator.navigateTo(from = old, destination = PersonKey()))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertTrue(navigator.navigateBack(from = current.copy(), reason = PopReason.SAVE))
         assertEquals(listOf(PeopleKey, covered), state.backStack)
         assertTrue(state.isActive(covered))
         assertEquals(PopReason.SAVE, state.popReason)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * StateRestorationTester speichert und restauriert den Zustand der tatsächlichen
 * Factory mit rememberNavBackStack. Der Test übergibt keine vorrestaurierte Liste
 * an einen Konstruktor. Er prüft Besuchsidentität und Guards nach Wiederherstellung.
 * Dies ist Saveable-State-Restore, kein vollständiger Android-Process-Death-Test.
 */
