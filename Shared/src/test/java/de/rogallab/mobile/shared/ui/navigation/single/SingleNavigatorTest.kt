package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SingleNavigatorTest {
   private val _state = SingleNavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(RootKey),
   )
   private val _navigator = SingleNavigator(_state)

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun coveredCallbacksCannotPushOrPop_andDoNotChangeSaveReason() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(_navigator.navigateTo(from = first, destination = second))
      _state.popReason = PopReason.SAVE
      assertFalse(_navigator.navigateTo(from = first, destination = DetailKey()))
      assertFalse(_navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertFalse(_navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertEquals(listOf(RootKey, first, second), _state.backStack)
      assertEquals(PopReason.SAVE, _state.popReason)
   }

   @Test fun duplicatePushAndPopFromANoLongerActiveEntryAreRejected() {
      val first = DetailKey(entityId = "person")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = first))
      assertFalse(_navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertTrue(_navigator.navigateBack(from = first, reason = PopReason.SAVE))
      assertFalse(_navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertEquals(listOf(RootKey), _state.backStack)
      assertEquals(PopReason.SAVE, _state.popReason)
   }

   @Test fun oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan() {
      val old = DetailKey(entityId = "same")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = old))
      assertTrue(_navigator.navigateBack(from = old))
      val current = DetailKey(entityId = "same")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = current))
      assertFalse(_navigator.navigateBack(from = old, reason = PopReason.SAVE))
      assertFalse(_navigator.navigateTo(from = old, destination = DetailKey()))
      assertEquals(PopReason.CANCEL, _state.popReason)
      assertEquals(listOf(RootKey, current), _state.backStack)
      val restored = Json.decodeFromString<DetailKey>(Json.encodeToString(current))
      assertTrue(_navigator.navigateBack(from = restored, reason = PopReason.SAVE))
      assertEquals(listOf(RootKey), _state.backStack)
   }

   @Test fun cancelPopReturnsToTheCoveredVisit_andSetsCancelOnlyWhenAccepted() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(_navigator.navigateTo(from = first, destination = second))
      _state.popReason = PopReason.SAVE
      assertTrue(_navigator.navigateBack(from = second))
      assertEquals(listOf(RootKey, first), _state.backStack)
      assertEquals(PopReason.CANCEL, _state.popReason)
      assertTrue(_state.isActive(first))
   }

   @Test fun rootPopWithEitherReasonIsRejectedWithoutChangingTheReason() {
      for (existing in PopReason.entries) {
         for (requested in PopReason.entries) {
            _state.popReason = existing
            assertFalse(_navigator.navigateBack(from = RootKey, reason = requested))
            assertEquals(listOf(RootKey), _state.backStack)
            assertEquals(existing, _state.popReason)
         }
      }
   }

   @Test fun systemBackPopsWithCancel_thenReturnsFalseWithoutChangingTheRootOrReason() {
      val visit = DetailKey(entityId = "person")
      assertTrue(_navigator.navigateTo(from = RootKey, destination = visit))
      _state.popReason = PopReason.SAVE
      assertTrue(_navigator.onSystemBack())
      assertEquals(listOf(RootKey), _state.backStack)
      assertEquals(PopReason.CANCEL, _state.popReason)
      for (reason in PopReason.entries) {
         _state.popReason = reason
         assertFalse(_navigator.onSystemBack())
         assertEquals(listOf(RootKey), _state.backStack)
         assertEquals(reason, _state.popReason)
      }
   }

   @Test fun logStackReportsTheCurrentStack() {
      _navigator.logStack("initial")
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial: RootKey") && it.contains("stack(1)") })
   }
}

/*
 * Test notes
 *
 * The SingleNavigator owns rules,
 * no domain storage or image operations.
 * Tests check callbacks at execution time, root protection and logging.
 * Unlike with several back stacks, System Back at the root changes neither
 * the stack nor the PopReason and reports false to the display.
 */
