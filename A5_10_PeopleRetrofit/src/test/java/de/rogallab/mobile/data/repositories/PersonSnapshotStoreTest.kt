package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import org.junit.Assert.*
import org.junit.Test

class PersonSnapshotStoreTest {
   private val ada = Person(id = "a", firstName = "Ada", lastName = "Lovelace")
   private val grace = Person(id = "g", firstName = "Grace", lastName = "Hopper")

   @Test fun fail_keepsTheLastInventory() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      val people = store.stateFlow.value.people
      val error = IllegalStateException("offline")
      store.fail(error)
      assertSame(people, store.stateFlow.value.people)
      assertSame(error, store.stateFlow.value.error)
   }

   @Test fun upsertAfterFailure_replacesById_sortsAndClearsError() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      store.fail(IllegalStateException("offline"))
      val changed = ada.copy(lastName = "Aardvark")
      store.upsert(changed)
      assertEquals(listOf(changed, grace), store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
      store.fail(IllegalStateException("again"))
      val new = Person(id = "n", firstName = "New", lastName = "Baker")
      store.upsert(new)
      assertEquals(listOf(changed, new, grace), store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
   }

   @Test fun removeAfterFailure_keepsOtherPeopleAndClearsError() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      store.fail(IllegalStateException("offline"))
      store.remove(ada.id)
      assertEquals(listOf(grace), store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
      store.fail(IllegalStateException("again"))
      store.remove("missing")
      assertEquals(listOf(grace), store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
   }

   @Test fun clearError_changesOnlyTheError() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      val people = store.stateFlow.value.people
      store.fail(IllegalStateException("offline"))
      store.clearError()
      assertSame(people, store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
   }

   @Test fun replace_sortsByBothNamesIgnoringCase_andClearsError() {
      val store = PersonSnapshotStore()
      store.fail(IllegalStateException("offline"))
      val first = ada.copy(id = "1", firstName = "anna", lastName = "BROWN")
      val second = ada.copy(id = "2", firstName = "Bob", lastName = "brown")
      val third = ada.copy(id = "3", firstName = "Aaron", lastName = "zebra")
      store.replace(listOf(third, second, first))
      assertEquals(listOf(first, second, third), store.stateFlow.value.people)
      assertNull(store.stateFlow.value.error)
      store.replace(emptyList())
      assertEquals(PersonSnapshotState(), store.stateFlow.value)
   }
}
