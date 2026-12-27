package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.repositories.FakePersonDao
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class PersonRepositoryTest {
   @Test fun removeDeletesTheStoredDtoForTheRequestedId() = runTest {
      val dao = FakePersonDao()
      val person = Person("Arne", "Arndt", id = "p1", imagePath = "/images/current.jpg")
      val other = Person("Berta", "Berg", id = "p2")
      val repository = PersonRepository(dao)
      repository.create(person).getOrThrow()
      repository.create(other).getOrThrow()

      assertTrue(repository.remove("p1").isSuccess)
      assertEquals(listOf(other), repository.observeAll().first().getOrThrow())
      assertNull(repository.findById("p1").getOrThrow())
      assertEquals(other, repository.findById("p2").getOrThrow())
      assertTrue(repository.remove("p1").exceptionOrNull() is NoSuchElementException)
   }

   @Test fun failedDeleteReturnsTheCauseAndKeepsThePerson() = runTest {
      val dao = FakePersonDao()
      val repository = PersonRepository(dao)
      val person = Person("Arne", "Arndt", id = "p1", imagePath = "/images/current.jpg")
      repository.create(person).getOrThrow()
      val failure = IllegalStateException("delete failed")
      dao.deleteFailure = failure

      assertSame(failure, repository.remove(person.id).exceptionOrNull())
      assertEquals(person, repository.findById(person.id).getOrThrow())
   }

   @Test fun failedLookupSkipsTheDelete() = runTest {
      val failure = IllegalStateException("lookup failed")
      var deletes = 0
      val dao = object : IPersonDao by FakePersonDao() {
         override suspend fun findById(personId: String): PersonDto? = throw failure
         override suspend fun delete(personDto: PersonDto) {
            deletes++
         }
      }

      assertSame(failure, PersonRepository(dao).remove("p1").exceptionOrNull())
      assertEquals(0, deletes)
   }

   @Test fun cancelledLookupPropagatesWithoutDeleting() = runTest {
      val cancellation = CancellationException("lookup cancelled")
      var deletes = 0
      val dao = object : IPersonDao by FakePersonDao() {
         override suspend fun findById(personId: String): PersonDto? = throw cancellation
         override suspend fun delete(personDto: PersonDto) {
            deletes++
         }
      }

      try {
         PersonRepository(dao).remove("p1")
         fail("Cancellation must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cancellation, cancelled)
      }
      assertEquals(0, deletes)
   }
}
