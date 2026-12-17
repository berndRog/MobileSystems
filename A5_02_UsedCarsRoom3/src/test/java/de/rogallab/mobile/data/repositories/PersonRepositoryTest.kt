package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class PersonRepositoryTest {
   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()


   @Before
   fun setup() {
      // Der JVM-Test verwendet die Standardausgabe des Loggers.
      Alog.set(useAndroidLog = false)
   }

   @After
   fun tearDown() {
      Alog.reset()
   }

   @Test
   fun create_persistsPerson() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = PersonRepository(FakePersonDao())
      val person = Person(
         id = "p-1",
         firstName = "Ada",
         lastName = "Lovelace",
         email = "ada.lovelace@example.org",
         phone = "+44 20 7946 0101",
         imagePath = "/images/ada.jpg",
      )

      assertEquals(null, repository.findById(person.id).getOrThrow())

      repository.create(person).getOrThrow()

      assertEquals(person, repository.findById(person.id).getOrThrow())
   }

   @Test
   fun updateAndRemove_returnDaoFailuresAsResults() = runTest(mainDispatcherRule.testDispatcher) {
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
   fun create_existingId_returnsFailureAndKeepsOriginal() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = PersonRepository(FakePersonDao())
      val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      assertEquals(Unit, repository.create(person).getOrThrow())

      assertTrue(repository.create(person.copy(firstName = "Changed")).isFailure)
      assertEquals(person, repository.findById(person.id).getOrThrow())
   }

   @Test
   fun updateAndRemove_unexpectedRowCounts_returnFailures() = runTest(mainDispatcherRule.testDispatcher) {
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
   fun writeOperations_rethrowCancellation() = runTest(mainDispatcherRule.testDispatcher) {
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
   fun create_invalidRowId_returnsFailure() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(id = "p1")
      val dao = object : IPersonDao by FakePersonDao() {
         override suspend fun insert(personDto: PersonDto): Long = -1L
      }
      assertTrue(PersonRepository(dao).create(person).exceptionOrNull() is IllegalStateException)
   }

   @Test
   fun findById_missing_returnsSuccessWithNull() = runTest(mainDispatcherRule.testDispatcher) {
      assertEquals(null, PersonRepository(FakePersonDao()).findById("missing").getOrThrow())
   }

   @Test
   fun findById_handlesExceptionsAndPropagatesCancellation() = runTest(mainDispatcherRule.testDispatcher) {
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

   @Test
   fun appModule_resolvesRepositoryWithDaoFromPlainAndCombinedContexts() = runTest(mainDispatcherRule.testDispatcher) {
      val value = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
      val dispatcherIo = StandardTestDispatcher(testScheduler, name = "repository IO")
      val contexts = listOf<CoroutineContext>(
         dispatcherIo,
         dispatcherIo + CoroutineName("Room queries"),
      )
      for (context in contexts) {
         val dao = FakePersonDao().apply { insert(value.toPersonDto()) }
         val application = koinApplication {
            modules(
               appModule(dispatcherIo = context),
               module { single<IPersonDao> { dao } },
            )
         }
         try {
            assertSame(context, application.koin.get<CoroutineContext>(named("dispatcherIo")))
            assertSame(dispatcherIo, application.koin.get<CoroutineDispatcher>(named("dispatcherIo")))
            val repository = application.koin.get<IPersonRepository>()
            assertSame(repository, application.koin.get<IPersonRepository>())
            assertEquals(value, repository.findById(value.id).getOrThrow())
         }
         finally {
            application.close()
         }
      }
   }

}