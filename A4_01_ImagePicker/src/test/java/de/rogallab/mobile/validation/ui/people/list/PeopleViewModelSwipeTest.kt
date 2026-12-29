package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.ui.people.list.*
import app.cash.turbine.test
import de.rogallab.mobile.R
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
class PeopleViewModelSwipeTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _ada = Person(
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/images/ada.jpg",
      id = "p1",
   )
   private val _grace = Person(firstName = "Grace", lastName = "Hopper", id = "p2")
   private val _stringProvider = FakeStringProvider()

   private fun createViewModel(
      repository: IPersonRepository,
   ) = PeopleViewModel(
      _repository = repository,
      _strings = _stringProvider,
      effectDelegate = EffectDelegate(),
      _timing = de.rogallab.mobile.AppTiming(delayRead = 0, delayWrite = 0),
   )

   @Test
   fun requestRemove_dismissedConfirmationKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            people.value = Result.success(listOf(_ada, _grace))
         }
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(_ada.id))
            advanceUntilIdle()

            val effect = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(_ada.id, effect.personId)
            assertEquals(
               _stringProvider.getString(
                  R.string.message_person_remove_confirm,
                  _ada.firstName,
                  _ada.lastName,
               ),
               effect.message,
            )
            assertEquals(
               _stringProvider.getString(R.string.action_confirm),
               effect.actionLabel,
            )
            assertEquals(emptyList<String>(), repository.removed)
            assertEquals(listOf(_ada, _grace), viewModel.stateFlow.value.people)

            cancelAndIgnoreRemainingEvents()
         }
         advanceUntilIdle()
         assertEquals(emptyList<String>(), repository.removed)
         assertEquals(listOf(_ada, _grace), viewModel.stateFlow.value.people)
      }

   @Test
   fun confirmRemove_deletesPersonAndUpdatesState() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            people.value = Result.success(listOf(_ada, _grace))
         }
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(PeopleIntent.RequestRemove(_ada.id))
            advanceUntilIdle()
            val confirmation = awaitItem() as PeopleEffect.ConfirmRemove
            assertEquals(emptyList<String>(), repository.removed)

            viewModel.onIntent(PeopleIntent.ConfirmRemove(confirmation.personId))
            advanceUntilIdle()
            assertTrue(awaitItem() is PeopleEffect.ShowMessage)
            cancelAndIgnoreRemainingEvents()
         }

         assertEquals(listOf(_ada.id), repository.removed)
         // The list changes when the repository emits an updated list.
         assertEquals(listOf(_ada, _grace), viewModel.stateFlow.value.people)
         repository.people.value = Result.success(listOf(_grace))
         advanceUntilIdle()
         assertEquals(listOf(_grace), viewModel.stateFlow.value.people)
      }

   @Test
   fun failedConfirmRemove_emitsErrorAndKeepsPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            people.value = Result.success(listOf(_ada, _grace))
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

}
