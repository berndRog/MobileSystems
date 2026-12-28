package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.R
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleUndoValidationTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val _ada = Person(id = "person-1", firstName = "Ada", lastName = "Lovelace")
   private val _grace = Person(id = "person-2", firstName = "Grace", lastName = "Hopper")
   private val _strings = FakeStringProvider()
   private val _repository = FakePersonRepository(listOf(_ada, _grace))

   private fun viewModel(delayWrite: Long = 0) = PeopleViewModel(
      _repository = _repository,
      _strings = _strings,
      effectDelegate = EffectDelegate(),
      _timing = AppTiming(delayRead = 0, delayWrite = delayWrite),
   )

   @Test
   fun dismissCommitsOnlyTheSelectedIdAndObservesLaterChanges() = runTest {
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(_ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertTrue(_repository.removed.isEmpty())

         viewModel.onIntent(PeopleIntent.CommitRemove(undo.personId))
         advanceUntilIdle()
         assertEquals(listOf(_ada.id), _repository.removed)
         assertEquals(listOf(_grace), _repository.peopleFlow.value.getOrThrow())
         assertEquals(listOf(_grace), viewModel.stateFlow.value.people)

         val updatedGrace = _grace.copy(phone = "123")
         _repository.peopleFlow.value = Result.success(listOf(updatedGrace))
         advanceUntilIdle()
         assertEquals(listOf(updatedGrace), viewModel.stateFlow.value.people)
      }
   }

   @Test
   fun failedDeleteShowsErrorAndMakesThePersonVisibleAgain() = runTest {
      _repository.removeResult = Result.failure(IllegalStateException("delete failed"))
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(_ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertEquals(listOf(_grace), viewModel.stateFlow.value.people)

         viewModel.onIntent(PeopleIntent.CommitRemove(undo.personId))
         assertEquals(
            PeopleEffect.ShowError(_strings.getString(R.string.error_person_remove)),
            awaitItem(),
         )
         assertEquals(listOf(_ada, _grace), viewModel.stateFlow.value.people)
         assertEquals(_ada.id, viewModel.stateFlow.value.restoredPersonId)
         assertTrue(_repository.created.isEmpty())
         assertTrue(_repository.updated.isEmpty())
         assertTrue(_repository.removed.isEmpty())
      }
   }

   @Test
   fun observationKeepsThePendingPersonHiddenUntilUndo() = runTest {
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(_ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo

         val updatedGrace = _grace.copy(phone = "123")
         _repository.peopleFlow.value = Result.success(listOf(_ada, updatedGrace))
         advanceUntilIdle()
         assertEquals(listOf(updatedGrace), viewModel.stateFlow.value.people)

         viewModel.onIntent(PeopleIntent.UndoRemove(undo.personId))
         advanceUntilIdle()
         assertEquals(listOf(_ada, updatedGrace), viewModel.stateFlow.value.people)
      }
   }

   @Test
   fun runningDeleteIsNoLongerOfferedForUndo() = runTest {
      val viewModel = viewModel(delayWrite = 1_000)
      advanceUntilIdle()
      viewModel.onIntent(PeopleIntent.Remove(_ada.id))
      viewModel.onIntent(PeopleIntent.Remove(_grace.id))
      assertEquals(
         listOf(_ada.id, _grace.id),
         viewModel.stateFlow.value.openUndos.map { it.personId },
      )

      viewModel.onIntent(PeopleIntent.CommitRemove(_ada.id))
      runCurrent()

      // The delete has started but is not finished. Only Grace can come back.
      assertTrue(_repository.removed.isEmpty())
      assertEquals(
         listOf(_grace.id),
         viewModel.stateFlow.value.openUndos.map { it.personId },
      )

      viewModel.onIntent(PeopleIntent.UndoRemove(_grace.id))
      assertTrue(viewModel.stateFlow.value.openUndos.isEmpty())
      advanceUntilIdle()
      assertEquals(listOf(_ada.id), _repository.removed)
   }
}
