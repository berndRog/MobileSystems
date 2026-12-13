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

// State-Abfragen und öffentliche Ansicht, ohne Navigationsbefehle oder fachliche ViewModels.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigationStateTest {
   private data class VisitKey(
      val id: String,
      val entryId: String,
   ) : NavKey
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   private fun stacks(): Map<TopLevelKey, MutableList<NavKey>> =
      topLevelKeys.associateWith { mutableStateListOf<NavKey>(it) }

   @Test fun startsOnTheStartTab_withOneRootPerStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertTrue(topLevelKeys.size >= 2)
      assertSame(home, state.startTopLevel)
      assertSame(home, state.selectedTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(state.stackFor(home), state.backStack)
   }

   @Test fun savedKeySelectsItsOwnStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(other))
      assertSame(other, state.selectedTopLevel)
      assertSame(home, state.startTopLevel)
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun ownerQueriesKeepIndependentHistories() {
      val stacks = stacks()
      val first = VisitKey(id = "same article", entryId = "first")
      val second = VisitKey(id = "same article", entryId = "second")
      stacks.getValue(home).add(first)
      stacks.getValue(other).add(second)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertEquals(listOf(home, first), state.stackFor(home))
      assertEquals(listOf(other, second), state.stackFor(other))
      assertEquals(first, state.backStack.last())
   }

   @Test fun activityRequiresSelectedOwnerAndValueEqualTopVisit() {
      val stacks = stacks()
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(home).add(visit)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertTrue(state.isActive(owner = home, key = visit.copy()))
      assertFalse(state.isActive(owner = home, key = home))
      assertFalse(state.isActive(owner = other, key = visit))
      assertFalse(state.isActive(owner = other, key = other))
      assertFalse(state.isActive(owner = home, key = visit.copy(entryId = "older visit")))
   }

   @Test fun activityReadsTheCurrentSelectionAndStackEnd() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val visit = VisitKey(id = "article", entryId = "visit")
      assertTrue(state.isActive(owner = home, key = home))
      stacks.getValue(home).add(visit)
      assertFalse(state.isActive(owner = home, key = home))
      assertTrue(state.isActive(owner = home, key = visit))
      selection.value = other
      assertFalse(state.isActive(owner = home, key = visit))
      assertTrue(state.isActive(owner = other, key = other))
   }

   @Test fun publicStackViewsAreStableAndCannotBeMutated() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      val view = state.stackFor(home)
      assertSame(view, state.stackFor(home))
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun liveViewsPreserveSnapshotReadsForDerivedState() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val top = derivedStateOf { state.backStack.last() }
      val view = state.backStack
      assertEquals(home, top.value)
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(home).add(visit)
      assertEquals(visit, top.value)
      assertEquals(listOf(home, visit), view)
      selection.value = other
      assertEquals(other, top.value)
   }

   @Test fun selectionDoesNotDependOnTheOrderOfStackEntries() {
      val selection = mutableStateOf<TopLevelKey>(other)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys,
         backStacks = stacks().entries.reversed().associate { it.toPair() },
         selectedTopLevelState = selection,
      )
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.backStack)
      assertSame(home, state.startTopLevel)
      assertSame(other, selection.value)
   }

   @Test fun initialPopReasonIsCancelEvenWithRestoredSelection() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(other))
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
 * Didaktik und Lernziele
 *
 * MultiNavigationState beschreibt Zustand: Startseite, gespeicherter TopLevelKey,
 * Besitzer-Stacks, aktiver Entry und PopReason. Die Tests brauchen keine UI,
 * Navigationseffekte, ViewModels oder Persistenz.
 * Wertgleiche wiederhergestellte Besuche bleiben aktiv; neue Besuchs-IDs nicht.
 * Unveränderbare Ansichten verhindern UI-Mutationen und behalten Snapshot-Reads.
 */
