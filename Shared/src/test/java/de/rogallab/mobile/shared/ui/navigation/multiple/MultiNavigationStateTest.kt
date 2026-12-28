package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The test checks the state queries and the public
// view of the back stacks.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigationStateTest {
   private data class VisitKey(
      val id: String,
      val entryId: String,
   ) : NavKey
   private val _home = topLevelKeys.first()
   private val _other = topLevelKeys.last()

   private fun stacks(): Map<TopLevelKey, MutableList<NavKey>> =
      topLevelKeys.associateWith { mutableStateListOf<NavKey>(it) }

   @Test fun startsOnTheStartTab_withOneRootPerStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(_home))
      assertTrue(topLevelKeys.size >= 2)
      assertSame(_home, state.startTopLevel)
      assertSame(_home, state.selectedTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(state.stackFor(_home), state.backStack)
   }

   @Test fun savedKeySelectsItsOwnStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(_other))
      assertSame(_other, state.selectedTopLevel)
      assertSame(_home, state.startTopLevel)
      assertEquals(listOf(_other), state.backStack)
   }

   @Test fun ownerQueriesKeepIndependentHistories() {
      val stacks = stacks()
      val first = VisitKey(id = "same article", entryId = "first")
      val second = VisitKey(id = "same article", entryId = "second")
      stacks.getValue(_home).add(first)
      stacks.getValue(_other).add(second)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(_home))
      assertEquals(listOf(_home, first), state.stackFor(_home))
      assertEquals(listOf(_other, second), state.stackFor(_other))
      assertEquals(first, state.backStack.last())
   }

   @Test fun activityRequiresSelectedOwnerAndValueEqualTopVisit() {
      val stacks = stacks()
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(_home).add(visit)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(_home))
      assertTrue(state.isActive(owner = _home, key = visit.copy()))
      assertFalse(state.isActive(owner = _home, key = _home))
      assertFalse(state.isActive(owner = _other, key = visit))
      assertFalse(state.isActive(owner = _other, key = _other))
      assertFalse(state.isActive(owner = _home, key = visit.copy(entryId = "older visit")))
   }

   @Test fun activityReadsTheCurrentSelectionAndStackEnd() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(_home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val visit = VisitKey(id = "article", entryId = "visit")
      assertTrue(state.isActive(owner = _home, key = _home))
      stacks.getValue(_home).add(visit)
      assertFalse(state.isActive(owner = _home, key = _home))
      assertTrue(state.isActive(owner = _home, key = visit))
      selection.value = _other
      assertFalse(state.isActive(owner = _home, key = visit))
      assertTrue(state.isActive(owner = _other, key = _other))
   }

   @Test fun publicStackViewsAreStableAndCannotBeMutated() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(_home))
      val view = state.stackFor(_home)
      assertSame(view, state.stackFor(_home))
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(_home), state.backStack)
   }

   @Test fun liveViewsPreserveSnapshotReadsForDerivedState() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(_home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val top = derivedStateOf { state.backStack.last() }
      val view = state.backStack
      assertEquals(_home, top.value)
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(_home).add(visit)
      assertEquals(visit, top.value)
      assertEquals(listOf(_home, visit), view)
      selection.value = _other
      assertEquals(_other, top.value)
   }

   @Test fun selectionDoesNotDependOnTheOrderOfStackEntries() {
      val selection = mutableStateOf<TopLevelKey>(_other)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys,
         backStacks = stacks().entries.reversed().associate { it.toPair() },
         selectedTopLevelState = selection,
      )
      assertSame(_other, state.selectedTopLevel)
      assertEquals(listOf(_other), state.backStack)
      assertSame(_home, state.startTopLevel)
      assertSame(_other, selection.value)
   }

   @Test fun initialPopReasonIsCancelEvenWithRestoredSelection() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(_other))
      assertEquals(PopReason.CANCEL, state.popReason)
   }
   @Test fun publicConfigurationIsAnImmutableCopy_andTwoStacksRemainIndependent() {
      val configured = mutableListOf<TopLevelKey>(FirstKey, SecondKey)
      val state = MultiNavigationState(
         topLevelKeys = configured,
         backStacks = configured.associateWith { mutableStateListOf<NavKey>(it) },
         selectedTopLevelState = mutableStateOf<TopLevelKey>(FirstKey),
      )
      configured.clear()
      assertEquals(listOf(FirstKey, SecondKey), state.topLevelKeys)
      assertThrows(UnsupportedOperationException::class.java) {
         (state.topLevelKeys as MutableList<TopLevelKey>).clear()
      }
      val navigator = MultiNavigator(state)
      val visit = DetailKey(id = "two-stack")
      assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = visit))
      navigator.selectTab(SecondKey)
      assertEquals(listOf(SecondKey), state.backStack)
      assertEquals(listOf(FirstKey, visit), state.stackFor(FirstKey))
   }

}

/*
 * Test notes
 *
 * MultiNavigationState describes state: start page, saved TopLevelKey,
 * back stacks per owner, active entry and PopReason.
 * The tests need no UI, navigation effects, ViewModels or persistence.
 * Restored visits that are equal by value stay active; new visit IDs do not.
 * The read-only views stay bound to the Compose state.
 */
