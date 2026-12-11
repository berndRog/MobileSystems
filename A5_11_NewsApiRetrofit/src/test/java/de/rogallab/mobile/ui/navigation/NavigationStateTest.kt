package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** State queries and exposure, without navigation commands or feature ViewModels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationStateTest {
   private data class VisitKey(val id: String, val entryId: String) : NavKey
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   private fun stacks(): Map<TopLevelKey, MutableList<NavKey>> =
      topLevelKeys.associateWith { mutableStateListOf<NavKey>(it) }

   @Test fun startsOnTheStartTab_withOneRootPerStack() {
      val state = NavigationState(stacks(), mutableIntStateOf(0))
      assertTrue(topLevelKeys.size >= 2)
      assertSame(home, state.startTopLevel)
      assertSame(home, state.selectedTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(state.stackFor(home), state.backStack)
   }

   @Test fun restoredIndexSelectsTheSavedTab() {
      val state = NavigationState(stacks(), mutableIntStateOf(topLevelKeys.lastIndex))
      assertSame(other, state.selectedTopLevel)
      assertSame(home, state.startTopLevel)
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun ownerQueriesKeepIndependentHistories() {
      val stacks = stacks()
      val first = VisitKey("same article", "first")
      val second = VisitKey("same article", "second")
      stacks.getValue(home).add(first)
      stacks.getValue(other).add(second)
      val state = NavigationState(stacks, mutableIntStateOf(0))
      assertEquals(listOf(home, first), state.stackFor(home))
      assertEquals(listOf(other, second), state.stackFor(other))
      assertEquals(first, state.backStack.last())
   }

   @Test fun activityRequiresSelectedOwnerAndValueEqualTopVisit() {
      val stacks = stacks()
      val visit = VisitKey("article", "visit")
      stacks.getValue(home).add(visit)
      val state = NavigationState(stacks, mutableIntStateOf(0))
      assertTrue(state.isActive(home, visit.copy()))
      assertFalse(state.isActive(home, home))
      assertFalse(state.isActive(other, visit))
      assertFalse(state.isActive(other, other))
      assertFalse(state.isActive(home, visit.copy(entryId = "older visit")))
   }

   @Test fun activityReadsTheCurrentSelectionAndStackEnd() {
      val stacks = stacks()
      val index = mutableIntStateOf(0)
      val state = NavigationState(stacks, index)
      val visit = VisitKey("article", "visit")
      assertTrue(state.isActive(home, home))
      stacks.getValue(home).add(visit)
      assertFalse(state.isActive(home, home))
      assertTrue(state.isActive(home, visit))
      index.intValue = topLevelKeys.lastIndex
      assertFalse(state.isActive(home, visit))
      assertTrue(state.isActive(other, other))
   }

   @Test fun publicStackViewsAreStableAndCannotBeMutated() {
      val state = NavigationState(stacks(), mutableIntStateOf(0))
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
      val index = mutableIntStateOf(0)
      val state = NavigationState(stacks, index)
      val top = derivedStateOf { state.backStack.last() }
      val view = state.backStack
      assertEquals(home, top.value)
      val visit = VisitKey("article", "visit")
      stacks.getValue(home).add(visit)
      assertEquals(visit, top.value)
      assertEquals(listOf(home, visit), view)
      index.intValue = topLevelKeys.lastIndex
      assertEquals(other, top.value)
   }

   @Test fun initialPopReasonIsCancelEvenWithRestoredSelection() {
      val state = NavigationState(stacks(), mutableIntStateOf(topLevelKeys.lastIndex))
      assertEquals(PopReason.CANCEL, state.popReason)
   }
}

/*
 * Didaktik und Lernziele
 *
 * NavigationState beschreibt Zustand: Startseite, gespeicherter Tab-Index,
 * Besitzer-Stacks, aktiver Entry und PopReason. Die Tests brauchen keine UI,
 * Navigationseffekte, ViewModels oder Persistenz.
 * Wertgleiche wiederhergestellte Besuche bleiben aktiv; neue Besuchs-IDs nicht.
 * Unveränderbare Ansichten verhindern UI-Mutationen und behalten Snapshot-Reads.
 */
