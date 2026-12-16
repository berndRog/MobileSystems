package de.rogallab.mobile.validation.data.readmodels

import de.rogallab.mobile.data.readmodels.*
import app.cash.turbine.test
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.data.repositories.FakePersonDao
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class PersonReadModelTest {
   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val ada = PersonDto(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = "ada@example.org",
      phone = "+44 1234",
      imagePath = "/images/ada.jpg",
   )
   private val grace = PersonDto("p2", "Grace", "Hopper", null, null, null)
   // Die erwartete Projektion wird unabhängig vom produktiven Mapper aufgebaut.
   private val adaItem = PersonListItem("p1", "Ada Lovelace", "ada@example.org", "+44 1234", "/images/ada.jpg")
   private val graceItem = PersonListItem("p2", "Grace Hopper", null, null, null)

   private fun observing(observation: Flow<List<PersonDto>>): IPersonDao =
      object : IPersonDao by FakePersonDao() {
         override fun observeAll(): Flow<List<PersonDto>> = observation
      }

   @Test
   fun observeListItems_mapsAllFieldsAndPreservesNulls() = runTest(mainDispatcherRule.testDispatcher) {
      val dao = observing(flow { emit(listOf(ada, grace)) })
      val readModel = PersonReadModel(dao, mainDispatcherRule.testDispatcher)

      assertEquals(listOf(adaItem, graceItem), readModel.observeListItems().first().getOrThrow())
   }

   @Test
   fun observeListItems_returnsUpstreamFailureAndCompletes() = runTest(mainDispatcherRule.testDispatcher) {
      val failure = IllegalStateException("observe failed")
      val dao = observing(flow {
         emit(listOf(ada))
         throw failure
      })

      PersonReadModel(dao, mainDispatcherRule.testDispatcher).observeListItems().test {
         assertEquals(listOf(adaItem), awaitItem().getOrThrow())
         val actual = awaitItem().exceptionOrNull()
         assertTrue(actual is IllegalStateException)
         assertEquals(failure.message, actual?.message)
         // Coroutine Stack Trace Recovery kann eine neue Exception erzeugen
         // und das Original als Ursache erhalten.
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

}
