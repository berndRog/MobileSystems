package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class MultiNavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun factoryRestoresAllThreeHistoriesTheirOwnersAndCrossFeatureVisits() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val person = DetailKey(id = "person")
      val fromPerson = DetailKey(id = "same-car")
      val fromCars = DetailKey(id = "same-car")
      val drive = DetailKey(id = "drive")
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = person))
         assertTrue(navigator.navigateTo(owner = FirstKey, from = person, destination = fromPerson))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = fromCars))
         navigator.selectTab(ThirdKey)
         assertTrue(navigator.navigateTo(owner = ThirdKey, from = ThirdKey, destination = drive))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ThirdKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, person, fromPerson), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey, fromCars), state.stackFor(SecondKey))
         assertEquals(listOf(ThirdKey, drive), state.backStack)
         assertTrue(state.isActive(owner = ThirdKey, key = drive.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = FirstKey, from = fromPerson, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         navigator.selectTab(FirstKey)
         assertTrue(navigator.navigateBack(owner = FirstKey, from = fromPerson.copy()))
         assertTrue(state.isActive(owner = FirstKey, key = person.copy()))
         assertEquals(listOf(SecondKey, fromCars), state.stackFor(SecondKey))
         assertEquals(listOf(ThirdKey, drive), state.stackFor(ThirdKey))
      }
   }
   @Test fun factoryRestoresSelectionAndBothHistories_withVisitIdentityAndGuards() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, SecondKey)) }
      val newsVisit = DetailKey(id = "https://example.test/news")
      val savedVisit = DetailKey(id = "https://example.test/saved")
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = newsVisit))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = savedVisit))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(SecondKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, newsVisit), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey, savedVisit), state.backStack)
         assertTrue(state.isActive(owner = SecondKey, key = savedVisit.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = FirstKey, from = newsVisit, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = SecondKey, from = savedVisit.copy()))
         navigator.selectTab(FirstKey)
         assertTrue(state.isActive(owner = FirstKey, key = newsVisit.copy()))
      }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Alle drei Bereichs-Keys werden mit dem produktiven Serializer gespeichert.
 * StateRestorationTester erzeugt neue Auswahl- und Stack-Instanzen. Fachliche IDs,
 * Besuchsidentität und Historienbesitzer bleiben einschließlich Person -> Fahrzeug
 * erhalten. Dies ist ein Saveable-State-Restore, kein vollständiger Prozesstod.
 */
