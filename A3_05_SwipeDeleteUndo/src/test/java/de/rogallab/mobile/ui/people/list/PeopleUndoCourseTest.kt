package de.rogallab.mobile.ui.people.list

import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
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
class PeopleUndoCourseTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   @Test
   fun undoRestoresTheOriginalPersonWithoutWriting() = runTest {
      val ada = Person(
         id = "person-1",
         firstName = "Ada",
         lastName = "Lovelace",
         email = "ada@example.org",
         phone = "0511 123",
         imagePath = "ada.jpg",
      )
      val repository = FakePersonRepository(listOf(ada))
      val viewModel = PeopleViewModel(
         _repository = repository,
         _strings = FakeStringProvider(),
         effectDelegate = EffectDelegate(),
         _timing = AppTiming(delayRead = 0, delayWrite = 0),
      )
      advanceUntilIdle()

      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada.id))
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertEquals(ada.id, undo.personId)
         assertTrue(viewModel.stateFlow.value.people.isEmpty())
         assertEquals(listOf(ada), repository.peopleFlow.value.getOrThrow())

         viewModel.onIntent(PeopleIntent.UndoRemove(undo.personId))
         advanceUntilIdle()

         assertEquals(listOf(ada), viewModel.stateFlow.value.people)
         assertEquals(ada.id, viewModel.stateFlow.value.restoredPersonId)
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
         assertTrue(repository.removed.isEmpty())
         expectNoEvents()
      }
   }
}
