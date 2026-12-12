package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class NavigationStateTest {
   private fun newState() = NavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(PeopleKey),
   )

   @Test fun startsWithPeopleRootAndCancelReason() {
      val state = newState()
      assertEquals(listOf(PeopleKey), state.backStack)
      assertTrue(state.isActive(PeopleKey))
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun publicStackViewIsStableAndCannotBeMutated() {
      val state = newState()
      val view = state.backStack
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(PeopleKey), state.backStack)
   }

   @Test fun publicViewRemainsLiveAndPreservesSnapshotReads() {
      val state = newState()
      val view = state.backStack
      val top = derivedStateOf { view.last() }
      assertEquals(PeopleKey, top.value)
      val person = PersonKey(personId = "person")
      state.mutableBackStack.add(person)
      assertSame(view, state.backStack)
      assertEquals(listOf(PeopleKey, person), view)
      assertEquals(person, top.value)
      assertFalse(state.isActive(PeopleKey))
      state.mutableBackStack.removeAt(1)
      assertEquals(PeopleKey, top.value)
      assertTrue(state.isActive(PeopleKey))
   }

   @Test fun activeVisitUsesRestoredValueEqualityIncludingEntryIdentity() {
      val state = newState()
      val person = PersonKey(personId = "person")
      state.mutableBackStack.add(person)
      val restored = Json.decodeFromString<PersonKey>(Json.encodeToString(person))
      assertNotSame(person, restored)
      assertTrue(state.isActive(restored))
      assertFalse(state.isActive(PersonKey(personId = "person")))
      assertFalse(state.isActive(PeopleKey))
   }

   @Test fun coveredAndRemovedVisitsAreInactive() {
      val state = newState()
      val first = PersonKey(personId = "same")
      val second = PersonKey(personId = "same")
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
 * Wertgleiche restaurierte Keys bezeichnen denselben Besuch; gleiche Fach-IDs
 * ohne gleiche entryId reichen für Aktivität nicht aus.
 */
