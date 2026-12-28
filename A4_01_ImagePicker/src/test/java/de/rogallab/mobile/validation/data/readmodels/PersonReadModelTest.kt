package de.rogallab.mobile.validation.data.readmodels

import de.rogallab.mobile.data.readmodels.PersonReadModel
import app.cash.turbine.test
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.data.repositories.FakePersonDao
import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class PersonReadModelTest {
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
   // Build expected items independently from the production mapper.
   private val _adaItem = PersonListItem("p1", "Ada Lovelace", "ada@example.org", "+44 1234", "/images/ada.jpg")
   private val _graceItem = PersonListItem("p2", "Grace Hopper", null, null, null)

   private fun observing(observation: Flow<List<PersonDto>>): IPersonDao =
      object : IPersonDao by FakePersonDao() {
         override fun observeAll(): Flow<List<PersonDto>> = observation
      }

   @Test
   fun observeListItems_mapsAllFieldsAndPreservesNulls() = runTest(mainDispatcherRule.testDispatcher) {
      val dao = observing(flow { emit(listOf(_ada, _grace)) })
      val readModel = PersonReadModel(dao, mainDispatcherRule.testDispatcher)

      assertEquals(listOf(_adaItem, _graceItem), readModel.observeListItems().first().getOrThrow())
   }

   @Test
   fun observeListItems_emitsEmptyAndUpdatedListsInDaoOrder() = runTest(mainDispatcherRule.testDispatcher) {
      val dao = FakePersonDao()
      val readModel = PersonReadModel(dao, mainDispatcherRule.testDispatcher)

      readModel.observeListItems().test {
         assertEquals(emptyList<PersonListItem>(), awaitItem().getOrThrow())
         dao.insert(_grace)
         assertEquals(listOf(_graceItem), awaitItem().getOrThrow())
         dao.insert(_ada)
         assertEquals(listOf(_graceItem, _adaItem), awaitItem().getOrThrow())
         dao.update(_ada.copy(lastName = "Byron"))
         assertEquals(listOf(_graceItem, _adaItem.copy(fullName = "Ada Byron")), awaitItem().getOrThrow())
         dao.delete(_grace)
         assertEquals(listOf(_adaItem.copy(fullName = "Ada Byron")), awaitItem().getOrThrow())
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun observeListItems_returnsUpstreamFailureAndCompletes() = runTest(mainDispatcherRule.testDispatcher) {
      val failure = IllegalStateException("observe failed")
      val dao = observing(flow {
         emit(listOf(_ada))
         throw failure
      })

      PersonReadModel(dao, mainDispatcherRule.testDispatcher).observeListItems().test {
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
   fun observeListItems_propagatesCancellation() = runTest(mainDispatcherRule.testDispatcher) {
      val cancellation = CancellationException("observe cancelled")
      val dao = observing(flow { throw cancellation })

      try {
         PersonReadModel(dao, mainDispatcherRule.testDispatcher).observeListItems().first()
         fail("CancellationException must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cancellation, cancelled)
      }
   }

   @Test
   fun observeListItems_canCollectAgainAfterFailure() = runTest(mainDispatcherRule.testDispatcher) {
      val failure = IllegalStateException("first collection failed")
      var collections = 0
      val dao = observing(flow {
         collections++
         if (collections == 1) throw failure
         emit(listOf(_ada))
      })
      val observation = PersonReadModel(dao, mainDispatcherRule.testDispatcher).observeListItems()

      assertSame(failure, observation.first().exceptionOrNull())
      assertEquals(listOf(_adaItem), observation.first().getOrThrow())
      assertEquals(2, collections)
   }

   @Test
   fun observeListItems_collectorCancellation_cancelsUpstream() = runTest(mainDispatcherRule.testDispatcher) {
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
      val results = mutableListOf<Result<List<PersonListItem>>>()
      val readModel = PersonReadModel(dao, mainDispatcherRule.testDispatcher)
      val collector = backgroundScope.launch { readModel.observeListItems().collect { results += it } }
      runCurrent()

      collector.cancelAndJoin()

      assertTrue(upstreamCancelled)
      assertEquals(listOf(listOf(_adaItem)), results.map { it.getOrThrow() })
   }

   @Test
   fun observeListItems_usesInjectedDispatcher() = runTest(mainDispatcherRule.testDispatcher) {
      val dispatcherIo = StandardTestDispatcher(testScheduler, name = "read model IO")
      var upstreamDispatcher: ContinuationInterceptor? = null
      val dao = observing(flow {
         upstreamDispatcher = currentCoroutineContext()[ContinuationInterceptor]
         emit(listOf(_ada))
      })

      assertEquals(listOf(_adaItem), PersonReadModel(dao, dispatcherIo).observeListItems().first().getOrThrow())
      assertSame(dispatcherIo, upstreamDispatcher)
   }

   @Test
   fun repositoryWritesReachTheReadModelThroughTheSharedDao() =
      runTest(mainDispatcherRule.testDispatcher) {
         val dao = FakePersonDao()
         val application = koinApplication {
            modules(
               appModule(dispatcherIo = mainDispatcherRule.testDispatcher),
               module { single<IPersonDao> { dao } },
            )
         }
         try {
            val readModel = application.koin.get<IPersonReadModel>()
            val repository = application.koin.get<IPersonRepository>()
            assertSame(readModel, application.koin.get<IPersonReadModel>())
            readModel.observeListItems().test {
               assertEquals(emptyList<PersonListItem>(), awaitItem().getOrThrow())
               repository.create(_ada.toPerson()).getOrThrow()
               assertEquals(listOf(_adaItem), awaitItem().getOrThrow())
               repository.remove(_ada.id).getOrThrow()
               assertEquals(emptyList<PersonListItem>(), awaitItem().getOrThrow())
               cancelAndIgnoreRemainingEvents()
            }
         }
         finally {
            application.close()
         }
      }
}
