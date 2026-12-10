package de.rogallab.mobile.ui.navigation

import android.app.Application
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
   @Test fun independentVisitsRestoreByValue_andPoppingKeepsRoot() {
      val first = PersonKey("same")
      val second = PersonKey("same")
      assertNotEquals(first, second)
      val restored = Json.decodeFromString<PersonKey>(Json.encodeToString(first))
      assertEquals(first, restored)
      assertNotSame(first, restored)
      val stack = mutableListOf<androidx.navigation3.runtime.NavKey>(PeopleKey)
      add(first, stack)
      add(second, stack)
      remove(stack)
      assertEquals(restored, stack.last())
      remove(stack)
      remove(stack)
      assertEquals(listOf(PeopleKey), stack)
   }

   @Test fun pushAndPopAreLoggedWithResultingStack() {
      ShadowLog.clear()
      val stack = mutableListOf<androidx.navigation3.runtime.NavKey>(PeopleKey)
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
