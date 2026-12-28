package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleDeleteValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _ada = Person(firstName = "Ada", lastName = "Lovelace", id = "p1")
   private val _grace = Person(firstName = "Grace", lastName = "Hopper", id = "p2")
   private val _stringProvider = FakeStringProvider()

   private fun createViewModel(repository: FakePersonRepository) =
      PeopleViewModel(
         _repository = repository,
         _strings = _stringProvider,
         effectDelegate = EffectDelegate(),
         _timing = AppTiming(0, 0),
      )

   @Test
   fun failedConfirmRemove_emitsErrorAndKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada, _grace)).apply {
            removeResult = Result.failure(IllegalStateException("delete failed"))
         }
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.ConfirmRemove(_ada.id))
            advanceUntilIdle()

            val error = awaitItem() as PeopleEffect.ShowError
            assertEquals(
               _stringProvider.getString(R.string.error_person_remove),
               error.message,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(_ada, _grace), viewModel.stateFlow.value.people)

            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun missingPerson_emitsOneErrorForRequestAndConfirmation() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(_ada))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()
      viewModel.effects.test {
         for (intent in listOf(PeopleIntent.RequestRemove("missing"), PeopleIntent.ConfirmRemove("missing"))) {
            viewModel.onIntent(intent)
            advanceUntilIdle()
            assertEquals(PeopleEffect.ShowError(_stringProvider.getString(R.string.error_person_not_found)), awaitItem())
            assertTrue(repository.removed.isEmpty())
            expectNoEvents()
         }
      }
   }

   @Test
   fun cancelledDelete_keepsThePersonWithoutAnErrorEffect() = runTest(mainDispatcherRule.testDispatcher) {
      val source = FakePersonRepository(listOf(_ada))
      val repository = object : IPersonRepository by source {
         override suspend fun remove(id: String): Result<Unit> =
            throw kotlinx.coroutines.CancellationException("delete cancelled")
      }
      val viewModel = PeopleViewModel(repository, _stringProvider, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.ConfirmRemove(_ada.id))
         advanceUntilIdle()
         assertTrue(source.removed.isEmpty())
         assertEquals(listOf(_ada), viewModel.stateFlow.value.people)
         expectNoEvents()
      }
   }
}
