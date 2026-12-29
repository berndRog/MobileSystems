package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.entities.Person
import app.cash.turbine.test
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.data.repositories.FakePersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class PersonRepositoryObservationTest {
   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _ada = PersonDto(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = "ada@example.org",
      phone = "+44 1234",
      imagePath = "/images/ada.jpg",
   )
   private val _grace = PersonDto(id = "p2", firstName = "Grace", lastName = "Hopper")
   // Build expected people independently from the production mapper.
   private val _adaItem = Person("Ada", "Lovelace", "ada@example.org", "+44 1234", "/images/ada.jpg", id = "p1")
   private val _graceItem = Person("Grace", "Hopper", id = "p2")

   private fun observing(observation: Flow<List<PersonDto>>): IPersonDao =
      object : IPersonDao by FakePersonDao() {
         override fun observeAll(): Flow<List<PersonDto>> = observation
      }

   @Test
   fun observeAll_mapsAllFieldsAndPreservesNulls() = runTest(mainDispatcherRule.testDispatcher) {
      val dao = observing(flow { emit(listOf(_ada, _grace)) })
      val repository = PersonRepository(dao)

      assertEquals(listOf(_adaItem, _graceItem), repository.observeAll().first().getOrThrow())
   }

   @Test
   fun observeAll_emitsEmptyAndUpdatedListsInDaoOrder() = runTest(mainDispatcherRule.testDispatcher) {
      val dao = FakePersonDao()
      val repository = PersonRepository(dao)

      repository.observeAll().test {
         assertEquals(emptyList<Person>(), awaitItem().getOrThrow())
         dao.insert(_grace)
         assertEquals(listOf(_graceItem), awaitItem().getOrThrow())
         dao.insert(_ada)
         assertEquals(listOf(_graceItem, _adaItem), awaitItem().getOrThrow())
         dao.update(_ada.copy(lastName = "Byron"))
         assertEquals(listOf(_graceItem, _adaItem.copy(lastName = "Byron")), awaitItem().getOrThrow())
         dao.delete(_grace)
         assertEquals(listOf(_adaItem.copy(lastName = "Byron")), awaitItem().getOrThrow())
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun observeAll_returnsUpstreamFailureAndCompletes() = runTest(mainDispatcherRule.testDispatcher) {
      val failure = IllegalStateException("observe failed")
      val dao = observing(flow {
         emit(listOf(_ada))
         throw failure
      })

      PersonRepository(dao).observeAll().test {
         assertEquals(listOf(_adaItem), awaitItem().getOrThrow())
         val actual = awaitItem().exceptionOrNull()
         assertTrue(actual is IllegalStateException)
         assertEquals(failure.message, actual?.message)
         // Coroutine stack trace recovery may wrap the original exception.
         assertTrue(actual === failure || actual?.cause === failure)
         awaitComplete()
      }
   }

   @Test
   fun observeAll_propagatesCancellation() = runTest(mainDispatcherRule.testDispatcher) {
      val cancellation = CancellationException("observe cancelled")
      val dao = observing(flow { throw cancellation })

      try {
         PersonRepository(dao).observeAll().first()
         fail("CancellationException must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cancellation, cancelled)
      }
   }

   @Test
   fun observeAll_canCollectAgainAfterFailure() = runTest(mainDispatcherRule.testDispatcher) {
      val failure = IllegalStateException("first collection failed")
      var collections = 0
      val dao = observing(flow {
         collections++
         if (collections == 1) throw failure
         emit(listOf(_ada))
      })
      val observation = PersonRepository(dao).observeAll()

      assertSame(failure, observation.first().exceptionOrNull())
      assertEquals(listOf(_adaItem), observation.first().getOrThrow())
      assertEquals(2, collections)
   }

   @Test
   fun observeAll_collectorCancellation_cancelsUpstream() = runTest(mainDispatcherRule.testDispatcher) {
      var upstreamCancelled = false
      val dao = observing(flow {
         try {
            emit(listOf(_ada))
            awaitCancellation()
         }
         finally {
            upstreamCancelled = true
         }
      })
      val results = mutableListOf<Result<List<Person>>>()
      val repository = PersonRepository(dao)
      val collector = backgroundScope.launch { repository.observeAll().collect { results += it } }
      runCurrent()

      collector.cancelAndJoin()

      assertTrue(upstreamCancelled)
      assertEquals(listOf(listOf(_adaItem)), results.map { it.getOrThrow() })
   }

   @Test
   fun repositoryWritesReachTheObservedListThroughTheSharedDao() =
      runTest(mainDispatcherRule.testDispatcher) {
         val dao = FakePersonDao()
         val application = koinApplication {
            modules(
               appModule(),
               module { single<IPersonDao> { dao } },
            )
         }
         try {
            val repository = application.koin.get<IPersonRepository>()
            assertSame(repository, application.koin.get<IPersonRepository>())
            repository.observeAll().test {
               assertEquals(emptyList<Person>(), awaitItem().getOrThrow())
               repository.create(_ada.toPerson()).getOrThrow()
               assertEquals(listOf(_adaItem), awaitItem().getOrThrow())
               repository.remove(_ada.id).getOrThrow()
               assertEquals(emptyList<Person>(), awaitItem().getOrThrow())
               cancelAndIgnoreRemainingEvents()
            }
         }
         finally {
            application.close()
         }
      }
}
