package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class SingleNavigationStateTest {
   private fun newState() = SingleNavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(RootKey),
   )

   @Test fun startsWithPeopleRootAndCancelReason() {
      val state = newState()
      assertEquals(listOf(RootKey), state.backStack)
      assertTrue(state.isActive(RootKey))
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun publicStackViewIsStableAndCannotBeMutated() {
      val state = newState()
      val view = state.backStack
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(RootKey), state.backStack)
   }

   @Test fun publicViewRemainsLiveAndPreservesSnapshotReads() {
      val state = newState()
      val view = state.backStack
      val top = derivedStateOf { view.last() }
      assertEquals(RootKey, top.value)
      val person = DetailKey(entityId = "person")
      state.mutableBackStack.add(person)
      assertSame(view, state.backStack)
      assertEquals(listOf(RootKey, person), view)
      assertEquals(person, top.value)
      assertFalse(state.isActive(RootKey))
      state.mutableBackStack.removeAt(1)
      assertEquals(RootKey, top.value)
      assertTrue(state.isActive(RootKey))
   }

   @Test fun activeVisitUsesRestoredValueEqualityIncludingEntryIdentity() {
      val state = newState()
      val person = DetailKey(entityId = "person")
      state.mutableBackStack.add(person)
      val restored = Json.decodeFromString<DetailKey>(Json.encodeToString(person))
      assertNotSame(person, restored)
      assertTrue(state.isActive(restored))
      assertFalse(state.isActive(DetailKey(entityId = "person")))
      assertFalse(state.isActive(RootKey))
   }

   @Test fun coveredAndRemovedVisitsAreInactive() {
      val state = newState()
      val first = DetailKey(entityId = "same")
      val second = DetailKey(entityId = "same")
      state.mutableBackStack.addAll(listOf(first, second))
      assertFalse(state.isActive(first))
      assertTrue(state.isActive(second))
      state.mutableBackStack.removeAt(2)
      assertFalse(state.isActive(second))
      assertTrue(state.isActive(first))
   }
}

/*
 * Didaktik und Lernziele
 *
 * Zustandstests prüfen die öffentliche, stabile und reaktive Ansicht.
 * Ein wertgleicher wiederhergestellter Key bezeichnet denselben Visit. Für den
 * aktiven Visit müssen sowohl die fachliche ID als auch die entryId passen.
 */
