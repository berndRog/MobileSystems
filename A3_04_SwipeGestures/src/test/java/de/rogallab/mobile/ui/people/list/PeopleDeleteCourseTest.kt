package de.rogallab.mobile.ui.people.list

import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleDeleteCourseTest {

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
   fun requestRemove_emitsConfirmationWithoutDeleting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada, _grace))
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
      }

   @Test
   fun confirmRemove_deletesPersonAndUpdatesState() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada, _grace))
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.onIntent(PeopleIntent.ConfirmRemove(_ada.id))
         advanceUntilIdle()

         assertEquals(listOf(_ada.id), repository.removed)
         assertEquals(listOf(_grace), viewModel.stateFlow.value.people)
      }
}
