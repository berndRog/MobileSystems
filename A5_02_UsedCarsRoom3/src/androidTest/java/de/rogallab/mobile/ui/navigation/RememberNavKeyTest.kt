package de.rogallab.mobile.ui.navigation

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
class RememberNavKeyTest {
   @get:Rule val compose = createComposeRule()

   private val serializer = TopLevelKeyStateSerializer

   @Test fun allThreeTopLevelKeysRoundTripThroughTheProductionSavedStateSerializer() {
      for (key in topLevelKeys) {
         val saved = encodeToSavedState(serializer, key)
         assertSame(key, decodeFromSavedState(serializer, saved))
         // The same serializer uses Navigation 3's class-name/key format, never a tab ordinal.
         val json = Json.encodeToString(serializer, key)
         assertTrue(json.contains(key.javaClass.name))
         assertFalse(json.contains("index", ignoreCase = true))
         assertSame(key, Json.decodeFromString(serializer, json))
      }
   }

   @Test fun aRestoredDetailKeyFallsBackToTheStartDestination() {
      val detail = CarKey(carId = "car")
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), detail)
      assertSame(topLevelKeys.first(), decodeFromSavedState(serializer, saved))
   }

   @Test fun selectedPeopleKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = TDrivesKey, selected = PeopleKey)
   }

   @Test fun selectedCarsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = PeopleKey, selected = CarsKey)
   }

   @Test fun selectedTestDrivesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = CarsKey, selected = TDrivesKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initial) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun factoryRestoresAllThreeHistoriesTheirOwnersAndCrossFeatureVisits() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: NavigationState
      restoration.setContent { state = rememberNavigationState() }
      val person = PersonKey(personId = "person")
      val fromPerson = CarKey(carId = "same-car")
      val fromCars = CarKey(carId = "same-car")
      val drive = TDriveKey(tDriveId = "drive")
      lateinit var original: NavigationState
      compose.runOnIdle {
         val navigator = Navigator(state)
         assertTrue(navigator.navigateTo(owner = PeopleKey, from = PeopleKey, destination = person))
         assertTrue(navigator.navigateTo(owner = PeopleKey, from = person, destination = fromPerson))
         navigator.selectTab(CarsKey)
         assertTrue(navigator.navigateTo(owner = CarsKey, from = CarsKey, destination = fromCars))
         navigator.selectTab(TDrivesKey)
         assertTrue(navigator.navigateTo(owner = TDrivesKey, from = TDrivesKey, destination = drive))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(TDrivesKey, state.selectedTopLevel)
         assertEquals(listOf(PeopleKey, person, fromPerson), state.stackFor(PeopleKey))
         assertEquals(listOf(CarsKey, fromCars), state.stackFor(CarsKey))
         assertEquals(listOf(TDrivesKey, drive), state.backStack)
         assertTrue(state.isActive(owner = TDrivesKey, key = drive.copy()))
         val navigator = Navigator(state)
         assertFalse(navigator.navigateBack(owner = PeopleKey, from = fromPerson, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         navigator.selectTab(PeopleKey)
         assertTrue(navigator.navigateBack(owner = PeopleKey, from = fromPerson.copy()))
         assertTrue(state.isActive(owner = PeopleKey, key = person.copy()))
         assertEquals(listOf(CarsKey, fromCars), state.stackFor(CarsKey))
         assertEquals(listOf(TDrivesKey, drive), state.stackFor(TDrivesKey))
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
