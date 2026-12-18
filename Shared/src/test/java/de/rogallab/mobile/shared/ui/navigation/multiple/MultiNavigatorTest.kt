package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.util.UUID

// The tests check navigation rules by the back stack state.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigatorTest {

   // Two visits of the same entity differ by their entryId.
   private data class VisitKey(
      val id: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   // The back stacks follow the structure of rememberMultiNavigationState
   // and use plain lists.
   private fun newState(selected: TopLevelKey = home) = MultiNavigationState(topLevelKeys = topLevelKeys,
      backStacks = topLevelKeys.associateWith { mutableListOf<NavKey>(it) },
      selectedTopLevelState = mutableStateOf(selected),
   )

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun tabChangeKeepsTheDetailEntryOfTheOtherStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")

      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)
      assertEquals(listOf(other), state.backStack)

      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
   }

   @Test fun navigationFromACoveredEntryIsIgnored() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val first = VisitKey(id = "a")

      assertTrue(navigator.navigateTo(owner = home, from = home, destination = first))
      // The second click still starts from the list entry, although the
      // detail already lies on top of it.
      assertFalse(navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "a")))
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun lateEffectOfAnOutgoingTab_cannotPushIntoAnyStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      navigator.selectTab(other)

      // The root entry still lies on top of its back stack.
      // Its tab has become inactive meanwhile.
      assertFalse(navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "late")))

      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      navigator.selectTab(home)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun outgoingDetailEntry_cannotPopAfterTabChange() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)

      assertFalse(navigator.navigateBack(owner = home, from = visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
   }

   @Test fun isActiveRequiresSelectedOwnerAndTopOfOwnerStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)

      assertTrue(state.isActive(owner = home, key = visit))
      // Entry verdeckt
      assertFalse(state.isActive(owner = home, key = home))
      // Falscher Owner
      assertFalse(state.isActive(owner = other, key = visit))

      navigator.selectTab(other)
      // Owner is not selected
      assertFalse(state.isActive(owner = home, key = visit))
      assertTrue(state.isActive(owner = other, key = other))
   }

   @Test fun oldVisitCannotCloseAReopenedVisit_andARestoredEqualVisitCanClose() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val old = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = old)
      navigator.navigateBack(owner = home, from = old)
      val current = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = current)

      assertFalse(navigator.navigateBack(owner = home, from = old, reason = PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
      assertTrue(navigator.navigateBack(owner = home, from = current.copy()))
   }

   @Test fun equalKeysInDifferentStacksStillRequireTheSelectedOwner() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)
      navigator.navigateTo(owner = other, from = other, destination = visit.copy())

      assertFalse(navigator.navigateBack(owner = home, from = visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
      assertTrue(navigator.navigateBack(owner = other, from = visit.copy()))
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun navigateBackPopsOnlyTheTopEntry_andStoresThePopReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val first = VisitKey(id = "a")
      val second = VisitKey(id = "b")
      navigator.navigateTo(owner = home, from = home, destination = first)
      navigator.navigateTo(owner = home, from = first, destination = second)

      assertFalse(navigator.navigateBack(owner = home, from = first))
      assertEquals(listOf(home, first, second), state.backStack)

      assertTrue(navigator.navigateBack(owner = home, from = second, reason = PopReason.SAVE))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun navigateBackNeverRemovesTheRoot() {
      val state = newState()
      val navigator = MultiNavigator(state)

      assertFalse(navigator.navigateBack(owner = home, from = home))
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackPopsTheVisibleStack_andReturnsFalseAtTheStartRoot() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "b"))

      assertTrue(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)

      // At the root entry of the start tab the navigator reports false,
      // so the caller can finish the Activity.
      assertFalse(navigator.onSystemBack())
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackOnAnotherTabPopsItsOwnStackFirst() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val homeVisit = VisitKey(id = "h")
      val otherVisit = VisitKey(id = "o")
      navigator.navigateTo(owner = home, from = home, destination = homeVisit)
      navigator.selectTab(other)
      navigator.navigateTo(owner = other, from = other, destination = otherVisit)

      assertTrue(navigator.onSystemBack())
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.stackFor(other))
      assertEquals(listOf(home, homeVisit), state.stackFor(home))
   }

   @Test fun systemBackAtAnotherRootReturnsToTheStartTab_withoutClearingStacks() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val homeVisit = VisitKey(id = "h")
      navigator.navigateTo(owner = home, from = home, destination = homeVisit)

      topLevelKeys.drop(1).forEach { tab ->
         navigator.selectTab(tab)
         assertTrue(navigator.onSystemBack())
         assertSame(home, state.selectedTopLevel)
         assertEquals(listOf(tab), state.stackFor(tab))
         assertEquals(listOf(home, homeVisit), state.backStack)
      }
   }

   @Test fun tabChangeAndBackToStartAreLogged() {
      val state = newState()
      val navigator = MultiNavigator(state)

      navigator.selectTab(other)
      navigator.onSystemBack()

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("select tab: $other") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("back to start from $other") })
   }

   @Test fun rejectedCallbacksDoNotChangeAnExistingSaveReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val old = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = old)
      assertTrue(navigator.navigateBack(owner = home, from = old, reason = PopReason.SAVE))
      val current = VisitKey(id = "article")
      assertTrue(navigator.navigateTo(owner = home, from = home, destination = current))
      assertFalse(navigator.navigateBack(owner = home, from = old, reason = PopReason.CANCEL))
      assertFalse(navigator.navigateTo(owner = home, from = old, destination = VisitKey(id = "late")))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
   }

   @Test fun rootPopWithSaveReasonIsRejectedWithoutChangingTheReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      assertFalse(navigator.navigateBack(owner = home, from = home, reason = PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun acceptedCancelAndSystemBackKeepTheirExistingReasonRules() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = visit.copy(entryId = "next"))
      assertTrue(navigator.navigateBack(owner = home, from = state.backStack.last(), reason = PopReason.CANCEL))
      assertEquals(PopReason.CANCEL, state.popReason)
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      // System Back also sets CANCEL at the root entry
      // before the navigator returns false.
      assertFalse(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun selectingTheCurrentTabDoesNotResetItsHistoryOrPopReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.logStacks("initial")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit)
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial $home") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add: $visit") && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop: $visit") && it.contains("stack(1)") })
   }

}

/*
 * Test notes
 *
 * MultiNavigator is tested with MultiNavigationState, plain lists and
 * MutableState<TopLevelKey>. The tests check owner and visit guards,
 * independent back stacks, root protection, PopReason and System Back.
 * Late callbacks do not change a stored SAVE reason.
 * Selecting a tab again keeps its back stack.
 * The tests also check log entries for the initial state, push and pop.
 * MultiNavigationStateTest checks the plain state queries.
 */
