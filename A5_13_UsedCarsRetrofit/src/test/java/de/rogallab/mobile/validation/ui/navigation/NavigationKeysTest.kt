package de.rogallab.mobile.validation.ui.navigation

import android.app.Application
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {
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
