package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test


class PersonRepositoryTest {
   @Test
   fun create_persistsPerson() = runTest {
      val repository = PersonRepository(FakePersonDao())
      val person = Person(
         id = "p-1",
         firstName = "Ada",
         lastName = "Lovelace",
         email = "ada.lovelace@example.org",
         phone = "+44 20 7946 0101",
         imagePath = "/images/ada.jpg",
      )

      assertEquals(Unit, repository.create(person).getOrThrow())
      assertEquals(person, repository.findById(person.id).getOrThrow())
   }

   @Test
   fun create_existingId_returnsFailureAndKeepsOriginal() = runTest {
      val repository = PersonRepository(FakePersonDao())
      val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      assertEquals(Unit, repository.create(person).getOrThrow())

      assertTrue(repository.create(person.copy(firstName = "Changed")).isFailure)
      assertEquals(person, repository.findById(person.id).getOrThrow())
   }

   @Test
   fun findById_missing_returnsSuccessWithNull() = runTest {
      assertEquals(null, PersonRepository(FakePersonDao()).findById("missing").getOrThrow())
   }
}
