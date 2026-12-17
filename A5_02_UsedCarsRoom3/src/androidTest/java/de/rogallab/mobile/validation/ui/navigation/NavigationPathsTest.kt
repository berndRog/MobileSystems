package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.ui.navigation.*
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationPathsTest {
   private val destinations: List<Pair<TopLevelKey, (String?) -> NavKey>> = listOf(
      PeopleKey to { id -> PersonKey(personId = id) },
      CarsKey to { id -> CarKey(carId = id) },
      TDrivesKey to { id -> TDriveKey(tDriveId = id) },
   )

   @get:org.junit.Rule val compose = androidx.compose.ui.test.junit4.createComposeRule()

   private fun newState(): MultiNavigationState {
      lateinit var state: MultiNavigationState
      compose.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      compose.waitForIdle()
      return state
   }

   @Test fun allThreeAreasSupportCreateEditSaveCancelAndProtectedRoots() {
      val state = newState()
      val navigator = MultiNavigator(state)
      destinations.forEach { (owner, createKey) ->
         navigator.selectTab(owner)
         val create = createKey(null)
         assertTrue(navigator.navigateTo(owner = owner, from = owner, destination = create))
         assertTrue(navigator.navigateBack(owner = owner, from = create, reason = PopReason.CANCEL))
         assertEquals(PopReason.CANCEL, state.popReason)
         val edit = createKey("entity")
         assertTrue(navigator.navigateTo(owner = owner, from = owner, destination = edit))
         assertFalse(navigator.navigateBack(owner = owner, from = create, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = owner, from = edit, reason = PopReason.SAVE))
         assertEquals(PopReason.SAVE, state.popReason)
         assertFalse(navigator.navigateBack(owner = owner, from = owner, reason = PopReason.CANCEL))
         assertEquals(PopReason.SAVE, state.popReason)
         assertEquals(listOf(owner), state.stackFor(owner))
      }
   }

   @Test fun personToCarReturnsToItsPerson_withoutTouchingCarsOrTestDrives() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val person = PersonKey(personId = "person")
      val fromPerson = CarKey(carId = "same-car")
      val fromCars = CarKey(carId = "same-car")
      val drive = TDriveKey(tDriveId = "drive")
      assertTrue(navigator.navigateTo(owner = PeopleKey, from = PeopleKey, destination = person))
      assertTrue(navigator.navigateTo(owner = PeopleKey, from = person, destination = fromPerson))
      navigator.selectTab(CarsKey)
      assertTrue(navigator.navigateTo(owner = CarsKey, from = CarsKey, destination = fromCars))
      navigator.selectTab(TDrivesKey)
      assertTrue(navigator.navigateTo(owner = TDrivesKey, from = TDrivesKey, destination = drive))
      assertFalse(navigator.navigateBack(owner = PeopleKey, from = fromPerson))
      navigator.selectTab(CarsKey)
      assertFalse(navigator.navigateBack(owner = PeopleKey, from = fromPerson))
      assertFalse(navigator.navigateBack(owner = CarsKey, from = fromPerson))
      navigator.selectTab(PeopleKey)
      assertTrue(navigator.navigateBack(owner = PeopleKey, from = fromPerson, reason = PopReason.CANCEL))
      assertEquals(person, state.backStack.last())
      assertEquals(listOf(CarsKey, fromCars), state.stackFor(CarsKey))
      assertEquals(listOf(TDrivesKey, drive), state.stackFor(TDrivesKey))
   }

   @Test fun systemBackFromOtherRootsRevealsTheEntirePeopleHistory_andKeepsTheThirdStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val person = PersonKey(personId = "person")
      val car = CarKey(carId = "car")
      assertTrue(navigator.navigateTo(owner = PeopleKey, from = PeopleKey, destination = person))
      navigator.selectTab(CarsKey)
      assertTrue(navigator.navigateTo(owner = CarsKey, from = CarsKey, destination = car))
      navigator.selectTab(TDrivesKey)
      assertTrue(navigator.onSystemBack())
      assertSame(PeopleKey, state.selectedTopLevel)
      assertEquals(listOf(PeopleKey, person), state.backStack)
      assertEquals(listOf(CarsKey, car), state.stackFor(CarsKey))
      navigator.selectTab(CarsKey)
      assertTrue(navigator.onSystemBack())
      assertSame(CarsKey, state.selectedTopLevel)
      assertTrue(navigator.onSystemBack())
      assertSame(PeopleKey, state.selectedTopLevel)
      assertEquals(person, state.backStack.last())
      assertTrue(navigator.onSystemBack())
      assertFalse(navigator.onSystemBack())
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
   }

   @Test fun oldVisitsOfEveryEntityAreRejected_andRestoredCurrentVisitsCanClose() {
      val serializer = NavKeySerializer<NavKey>()
      val state = newState()
      val navigator = MultiNavigator(state)
      destinations.forEach { (owner, createKey) ->
         navigator.selectTab(owner)
         val old = createKey("same-entity")
         assertTrue(navigator.navigateTo(owner = owner, from = owner, destination = old))
         assertTrue(navigator.navigateBack(owner = owner, from = old))
         val current = createKey("same-entity")
         assertTrue(navigator.navigateTo(owner = owner, from = owner, destination = current))
         assertFalse(navigator.navigateBack(owner = owner, from = old, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         val restored = Json.decodeFromString(serializer, Json.encodeToString(serializer, current))
         assertTrue(navigator.navigateBack(owner = owner, from = restored, reason = PopReason.SAVE))
         assertEquals(listOf(owner), state.backStack)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Dieselben Navigationsregeln gelten für alle drei Fachbereiche. Der Besitzer
 * einer Historie ist unabhängig vom Typ der angezeigten Entität. Tests
 * für akzeptiertes Closing prüfen hier nur den MultiNavigator. Validierung,
 * Busy-Guards, Bildsession und fehlgeschlagene Speicheraktionen bleiben
 * durch die vorhandenen Feature- und instrumentierten UI-Tests abgesichert.
 */
