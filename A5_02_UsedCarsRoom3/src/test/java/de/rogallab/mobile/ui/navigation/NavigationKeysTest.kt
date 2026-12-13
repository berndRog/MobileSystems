package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.People
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.R
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {
   @Test fun configuredLabelsAndIconsRemainDistinctAndUsable() {
      org.junit.Assert.assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         org.junit.Assert.assertTrue(key.icon.defaultWidth.value > 0)
         org.junit.Assert.assertTrue(key.icon.defaultHeight.value > 0)
      }
   }

   @Test fun peopleCarsAndTestDrivesKeepTheirOrderLabelsAndIcons() {
      assertEquals(listOf(PeopleKey, CarsKey, TDrivesKey), topLevelKeys)
      assertEquals(Icons.Filled.People, PeopleKey.icon)
      assertEquals(Icons.Filled.DirectionsCar, CarsKey.icon)
      assertEquals(Icons.Filled.Event, TDrivesKey.icon)
      assertEquals(R.string.navigation_people, PeopleKey.labelRes)
      assertEquals(R.string.navigation_cars, CarsKey.labelRes)
      assertEquals(R.string.navigation_test_drives, TDrivesKey.labelRes)
   }

   @Test fun allRootsSerializeWithoutUiFieldsAndRestoreToTheSameObjects() {
      assertEquals("{}", Json.encodeToString(PeopleKey.serializer(), PeopleKey))
      assertEquals("{}", Json.encodeToString(CarsKey.serializer(), CarsKey))
      assertEquals("{}", Json.encodeToString(TDrivesKey.serializer(), TDrivesKey))
      for (key in topLevelKeys) {
         val json = Json.encodeToString(androidx.navigation3.runtime.serialization.NavKeySerializer<androidx.navigation3.runtime.NavKey>(), key)
         assertFalse(json.contains("icon"))
         assertFalse(json.contains("labelRes"))
         assertSame(key, Json.decodeFromString(androidx.navigation3.runtime.serialization.NavKeySerializer<androidx.navigation3.runtime.NavKey>(), json))
      }
   }

   @Test fun createAndEditVisitsOfEveryEntityRestoreTheirBusinessAndVisitIdentity() {
      val keys = listOf(
         PersonKey(), PersonKey(personId = "person"),
         CarKey(), CarKey(carId = "car"),
         TDriveKey(), TDriveKey(tDriveId = "drive"),
      )
      val serializer = androidx.navigation3.runtime.serialization.NavKeySerializer<NavKey>()
      for (key in keys) {
         val restored = Json.decodeFromString(serializer, Json.encodeToString(serializer, key))
         assertEquals(key, restored)
         assertNotSame(key, restored)
      }
   }

   @Test fun repeatedCreateAndEditRequestsAlwaysReceiveANewVisit() {
      val factories: List<(String?) -> NavKey> = listOf(
         { PersonKey(personId = it) },
         { CarKey(carId = it) },
         { TDriveKey(tDriveId = it) },
      )
      factories.forEach { factory ->
         listOf(null, "same-entity").forEach { id ->
            assertNotEquals(factory(id), factory(id))
         }
      }
   }
}
