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

   private val ada = Person(id = "person-1", firstName = "Ada", lastName = "Lovelace")
   private val grace = Person(id = "person-2", firstName = "Grace", lastName = "Hopper")
   private val strings = FakeStringProvider()
   private val repository = FakePersonRepository(listOf(ada, grace))

   private fun viewModel(delayWrite: Long = 0) = PeopleViewModel(
      repository = repository,
      strings = strings,
      effectDelegate = EffectDelegate(),
      timing = AppTiming(delayRead = 0, delayWrite = delayWrite),
   )

   @Test
   fun dismissCommitsOnlyTheSelectedIdAndObservesLaterChanges() = runTest {
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertTrue(repository.removed.isEmpty())

         viewModel.onIntent(PeopleIntent.CommitRemove(undo.personId))
         advanceUntilIdle()
         assertEquals(listOf(ada.id), repository.removed)
         assertEquals(listOf(grace), repository.peopleFlow.value.getOrThrow())
         assertEquals(listOf(grace), viewModel.stateFlow.value.people)

         val updatedGrace = grace.copy(phone = "123")
         repository.peopleFlow.value = Result.success(listOf(updatedGrace))
         advanceUntilIdle()
         assertEquals(listOf(updatedGrace), viewModel.stateFlow.value.people)
      }
   }

   @Test
   fun failedDeleteShowsErrorAndMakesThePersonVisibleAgain() = runTest {
      repository.removeResult = Result.failure(IllegalStateException("delete failed"))
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertEquals(listOf(grace), viewModel.stateFlow.value.people)

         viewModel.onIntent(PeopleIntent.CommitRemove(undo.personId))
         assertEquals(
            PeopleEffect.ShowError(strings.getString(R.string.error_person_remove)),
            awaitItem(),
         )
         assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
         assertEquals(ada.id, viewModel.stateFlow.value.restoredPersonId)
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
         assertTrue(repository.removed.isEmpty())
      }
   }

   @Test
   fun observationKeepsThePendingPersonHiddenUntilUndo() = runTest {
      val viewModel = viewModel()
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo

         val updatedGrace = grace.copy(phone = "123")
         repository.peopleFlow.value = Result.success(listOf(ada, updatedGrace))
         advanceUntilIdle()
         assertEquals(listOf(updatedGrace), viewModel.stateFlow.value.people)

         viewModel.onIntent(PeopleIntent.UndoRemove(undo.personId))
         advanceUntilIdle()
         assertEquals(listOf(ada, updatedGrace), viewModel.stateFlow.value.people)
      }
   }

   @Test
   fun runningDeleteIsNoLongerOfferedForUndo() = runTest {
      val viewModel = viewModel(delayWrite = 1_000)
      advanceUntilIdle()
      viewModel.onIntent(PeopleIntent.Remove(ada.id))
      viewModel.onIntent(PeopleIntent.Remove(grace.id))
      assertEquals(
         listOf(ada.id, grace.id),
         viewModel.stateFlow.value.openUndos.map { it.personId },
      )

      viewModel.onIntent(PeopleIntent.CommitRemove(ada.id))
      runCurrent()

      // The delete has started but is not finished. Only Grace can come back.
      assertTrue(repository.removed.isEmpty())
      assertEquals(
         listOf(grace.id),
         viewModel.stateFlow.value.openUndos.map { it.personId },
      )

      viewModel.onIntent(PeopleIntent.UndoRemove(grace.id))
      assertTrue(viewModel.stateFlow.value.openUndos.isEmpty())
      advanceUntilIdle()
      assertEquals(listOf(ada.id), repository.removed)
   }
}
