package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import org.junit.Assert.*
import org.junit.Test

class PersonSnapshotStoreTest {
   private val ada = Person(id = "a", firstName = "Ada", lastName = "Lovelace")
   private val grace = Person(id = "g", firstName = "Grace", lastName = "Hopper")

   @Test fun initialSnapshot_isEmpty() {
      val store = PersonSnapshotStore()
      assertEquals(emptyList<Person>(), store.stateFlow.value)
   }

   @Test fun upsert_replacesByIdAndSorts() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      val changed = ada.copy(lastName = "Aardvark")

      store.upsert(changed)

      assertEquals(listOf(changed, grace), store.stateFlow.value)
   }

   @Test fun upsert_insertsAndSorts() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      val new = Person(id = "n", firstName = "New", lastName = "Baker")

      store.upsert(new)

      assertEquals(listOf(new, grace, ada), store.stateFlow.value)
   }

   @Test fun remove_keepsOtherPeople() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))

      store.remove(ada.id)

      assertEquals(listOf(grace), store.stateFlow.value)
   }

   @Test fun remove_missingId_keepsInventory() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))

      store.remove("missing")

      assertEquals(listOf(grace, ada), store.stateFlow.value)
   }

   @Test fun replace_sortsByBothNamesIgnoringCase() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))
      val first = ada.copy(id = "1", firstName = "anna", lastName = "BROWN")
      val second = ada.copy(id = "2", firstName = "Bob", lastName = "brown")
      val third = ada.copy(id = "3", firstName = "Aaron", lastName = "zebra")

      store.replace(listOf(third, second, first))

      assertEquals(listOf(first, second, third), store.stateFlow.value)
   }

   @Test fun replace_withEmptyList_clearsInventory() {
      val store = PersonSnapshotStore()
      store.replace(listOf(ada, grace))

      store.replace(emptyList())

      assertEquals(emptyList<Person>(), store.stateFlow.value)
   }
}
