package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.ui.navigation.comp.add
import de.rogallab.mobile.ui.navigation.comp.remove
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackStackOperationsTest {
   @Test fun sameCarInDifferentHistoriesAndRepeatedVisitsRemainIndependent() {
      val people = mutableListOf<NavKey>(PeopleKey)
      val cars = mutableListOf<NavKey>(CarsKey)
      val person = PersonKey("person")
      val fromPerson = CarKey("car")
      val fromCars = CarKey("car")
      add(person, people)
      add(fromPerson, people)
      add(fromCars, cars)
      assertNotEquals(fromPerson, fromCars)
      remove(people)
      assertEquals(person, people.last())
      assertEquals(fromCars, cars.last())
      remove(people)
      remove(people)
      remove(cars)
      remove(cars)
      assertEquals(listOf(PeopleKey), people)
      assertEquals(listOf(CarsKey), cars)
      val drives = mutableListOf<NavKey>(TDrivesKey)
      remove(drives)
      assertEquals(listOf(TDrivesKey), drives)
   }

   @Test fun equalRestoredKeysKeepVisitIdentity() {
      val key = CarKey("car")
      val restored = Json.decodeFromString<CarKey>(Json.encodeToString(key))
      assertEquals(key, restored)
      assertNotSame(key, restored)
      assertNotEquals(key, CarKey("car"))
   }

   @Test fun pushPopAndRootProtectionAreLogged() {
      ShadowLog.clear()
      val stack = mutableListOf<NavKey>(PeopleKey)
      val visit = PersonKey("person")
      add(visit, stack)
      remove(stack)
      remove(stack)
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("pop ignored - root remains") })
   }
}
