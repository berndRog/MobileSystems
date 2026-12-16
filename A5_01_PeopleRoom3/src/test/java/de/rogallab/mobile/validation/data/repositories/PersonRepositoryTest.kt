package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.repositories.FakePersonDao
import de.rogallab.mobile.data.repositories.PersonRepository

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Test


class PersonRepositoryTest {
   @Test
   fun updateAndRemove_returnDaoFailuresAsResults() = runTest {
      val dao = FakePersonDao()
      val repository = PersonRepository(dao)
      val person = Person(
         id = "p-1",
         firstName = "Ada",
         lastName = "Lovelace"
      )

      assertEquals(Unit, repository.create(person).getOrThrow())
      dao.updateFailure = IllegalStateException("update failed")
      dao.deleteFailure = IllegalStateException("delete failed")
      assertTrue(repository.update(person).isFailure)
      assertTrue(repository.remove(person.id).isFailure)
      assertEquals(person, repository.findById(person.id).getOrThrow())

      dao.updateFailure = null
      dao.deleteFailure = null
      assertEquals(Unit, repository.update(person).getOrThrow())
      assertEquals(Unit, repository.remove(person.id).getOrThrow())
      assertEquals(null, repository.findById(person.id).getOrThrow())
   }

   @Test
   fun updateAndRemove_unexpectedRowCounts_returnFailures() = runTest {
      val person = Person(id = "missing")
      for (rows in listOf(-1, 0, 2)) {
         val dao = object : IPersonDao by FakePersonDao() {
            override suspend fun update(personDto: PersonDto): Int = rows
            override suspend fun deleteById(personId: String): Int = rows
         }
         val repository = PersonRepository(dao)
         assertTrue(repository.update(person).exceptionOrNull() is IllegalStateException)
         assertTrue(repository.remove(person.id).exceptionOrNull() is IllegalStateException)
      }
   }

   @Test
   fun writeOperations_rethrowCancellation() = runTest {
      val cancellation = CancellationException("write cancelled")
      val dao = FakePersonDao().apply {
         insertFailure = cancellation
         updateFailure = cancellation
         deleteFailure = cancellation
      }
      val repository = PersonRepository(dao)
      val person = Person(id = "p1")
      val operations: List<suspend () -> Result<Unit>> = listOf(
         { repository.create(person) },
         { repository.update(person) },
         { repository.remove(person.id) },
      )
      for (operation in operations) {
         try {
            operation()
            fail("CancellationException must propagate")
         }
         catch (cancelled: CancellationException) {
            assertSame(cancellation, cancelled)
         }
      }
   }

   @Test
   fun create_invalidRowId_returnsFailure() = runTest {
      val person = Person(id = "p1")
      val dao = object : IPersonDao by FakePersonDao() {
         override suspend fun insert(personDto: PersonDto): Long = -1L
      }
      assertTrue(PersonRepository(dao).create(person).exceptionOrNull() is IllegalStateException)
   }

   @Test
   fun findById_handlesExceptionsAndPropagatesCancellation() = runTest {
      val failure = IllegalStateException("read failed")
      val cancellation = CancellationException("read cancelled")
      for (throwable in listOf(failure, cancellation)) {
         val dao = object : IPersonDao by FakePersonDao() {
            override suspend fun findById(personId: String): PersonDto? = throw throwable
         }
         val repository = PersonRepository(dao)
         if (throwable is CancellationException) {
            try {
               repository.findById("id")
               fail("CancellationException must propagate")
            }
            catch (cancelled: CancellationException) {
               assertSame(cancellation, cancelled)
            }
         } else {
            assertSame(failure, repository.findById("id").exceptionOrNull())
         }
      }
   }

}
