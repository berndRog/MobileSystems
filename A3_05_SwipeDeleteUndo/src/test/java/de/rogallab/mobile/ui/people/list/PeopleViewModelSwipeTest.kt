package de.rogallab.mobile.ui.people.list

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.removal.VisualRemovalDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelSwipeTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val ada = Person(firstName = "Ada", lastName = "Lovelace", id = "p1")
   private val grace = Person(firstName = "Grace", lastName = "Hopper", id = "p2")
   private val stringProvider = FakeStringProvider()

   // Für jeden Test ein ViewModel mit eigenem temporärem Entfernen-State erzeugen.
   private fun createViewModel(repository: FakePersonRepository) =
      PeopleViewModel(
         _repository = repository,
         _stringProvider = stringProvider,
         _visualRemoval = VisualRemovalDelegate<Person> { person -> person.id },
         _effectDelegate = EffectDelegate(),
      )

   @Test
   fun failedObservation_staysVisibleUntilRetry() = runTest(mainDispatcherRule.testDispatcher) {
      val source = FakePersonRepository().apply {
         peopleFlow.value = Result.failure(IllegalStateException("offline"))
      }
      var observations = 0
      val repository = object : IPersonRepository by source {
         override fun observeAll(): Flow<Result<List<Person>>> {
            observations++
            return source.observeAll()
         }
      }
      val viewModel = PeopleViewModel(
         repository, stringProvider,
         VisualRemovalDelegate<Person> { person -> person.id }, EffectDelegate(),
      )
      advanceUntilIdle()

      assertEquals(stringProvider.getString(R.string.error_people_observe),
         viewModel.stateFlow.value.loadFailure)
      source.peopleFlow.value = Result.success(listOf(ada))
      advanceUntilIdle()
      assertTrue(viewModel.stateFlow.value.people.isEmpty())

      viewModel.onIntent(PeopleIntent.RetryLoad)
      advanceUntilIdle()
      assertEquals(2, observations)
      assertEquals(listOf(ada), viewModel.stateFlow.value.people)
      assertNull(viewModel.stateFlow.value.loadFailure)
      assertFalse(viewModel.stateFlow.value.isLoading)
   }

   @Test
   fun remove_hidesPersonButDoesNotTouchRepository() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada))
         advanceUntilIdle()

         assertEquals(listOf(grace), viewModel.stateFlow.value.people)
         assertNull(viewModel.stateFlow.value.restoredPersonId)
         assertTrue(repository.removed.isEmpty())

         val effect = awaitItem() as PeopleEffect.ShowUndo
         assertEquals("p1", effect.personId)
         assertEquals(
            stringProvider.getString(R.string.message_person_removed, "Ada Lovelace"),
            effect.message,
         )
         assertEquals(stringProvider.getString(R.string.action_undo), effect.actionLabel)
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun undoRemove_restoresPersonAndExposesRestoreTarget() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.onIntent(PeopleIntent.Remove(ada))
      advanceUntilIdle()
      viewModel.onIntent(PeopleIntent.UndoRemove("p1"))
      advanceUntilIdle()

      assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
      assertEquals("p1", viewModel.stateFlow.value.restoredPersonId)
      assertTrue(repository.removed.isEmpty())
   }

   @Test
   fun restoreHandled_clearsRestoreTarget() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.onIntent(PeopleIntent.Remove(ada))
      advanceUntilIdle()
      viewModel.onIntent(PeopleIntent.UndoRemove("p1"))
      advanceUntilIdle()
      assertEquals("p1", viewModel.stateFlow.value.restoredPersonId)

      viewModel.onIntent(PeopleIntent.RestoreHandled)
      advanceUntilIdle()

      assertNull(viewModel.stateFlow.value.restoredPersonId)
      assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
   }

   @Test
   fun commitRemove_deletesFromRepositoryOnlyAfterUndoWindow() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.onIntent(PeopleIntent.Remove(ada))
      advanceUntilIdle()
      assertTrue(repository.removed.isEmpty())

      viewModel.onIntent(PeopleIntent.CommitRemove("p1"))
      advanceUntilIdle()

      assertEquals(listOf(ada), repository.removed)
      assertEquals(listOf(grace), viewModel.stateFlow.value.people)
   }

   @Test
   fun failedCommit_restoresPersonAndExposesRestoreTarget() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace)).apply {
         removeResult = Result.failure(IllegalStateException("delete failed"))
      }
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.onIntent(PeopleIntent.Remove(ada))
      advanceUntilIdle()

      viewModel.effects.test {
         // Den bereits gepufferten Undo-Effect der visuellen Entfernung ignorieren.
         assertTrue(awaitItem() is PeopleEffect.ShowUndo)

         viewModel.onIntent(PeopleIntent.CommitRemove("p1"))
         advanceUntilIdle()

         val error = awaitItem() as PeopleEffect.ShowError
         assertEquals(stringProvider.getString(R.string.error_person_remove), error.message)
         assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
         assertEquals("p1", viewModel.stateFlow.value.restoredPersonId)
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun removingSamePersonTwice_createsOnlyOnePendingUndo() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada))
         viewModel.onIntent(PeopleIntent.Remove(ada))
         advanceUntilIdle()

         assertTrue(awaitItem() is PeopleEffect.ShowUndo)
         expectNoEvents()
         assertEquals(listOf(grace), viewModel.stateFlow.value.people)
         assertTrue(repository.removed.isEmpty())
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun commitUnknownPerson_doesNotTouchRepository() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()

      viewModel.onIntent(PeopleIntent.CommitRemove("unknown"))
      advanceUntilIdle()

      assertTrue(repository.removed.isEmpty())
      assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
   }
   @Test
   fun bufferedUndoAndNavigation_keepThePendingRemovalAvailable() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace))
      val viewModel = createViewModel(repository)
      advanceUntilIdle()
      // Navigation darf weder das langlebige Listen-ViewModel noch dessen Undo-State beenden.
      viewModel.onIntent(PeopleIntent.Remove(ada))
      advanceUntilIdle()
      viewModel.onIntent(PeopleIntent.Detail(grace.id))
      advanceUntilIdle()

      viewModel.effects.test {
         val undo = awaitItem() as PeopleEffect.ShowUndo
         assertEquals(ada.id, undo.personId)
         assertEquals(PeopleEffect.NavigateTo(grace.id), awaitItem())
         assertEquals(listOf(grace), viewModel.stateFlow.value.people)
         viewModel.onIntent(PeopleIntent.UndoRemove(undo.personId))
         advanceUntilIdle()
         assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
         assertTrue(repository.removed.isEmpty())
         expectNoEvents()
      }
   }

   @Test
   fun cancelledCommitResult_preservesFailureRestoreWithoutAnErrorEffect() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository(listOf(ada, grace)).apply {
         removeResult = Result.failure(kotlinx.coroutines.CancellationException("delete cancelled"))
      }
      val viewModel = createViewModel(repository)
      advanceUntilIdle()
      viewModel.effects.test {
         viewModel.onIntent(PeopleIntent.Remove(ada))
         advanceUntilIdle()
         assertTrue(awaitItem() is PeopleEffect.ShowUndo)
         viewModel.onIntent(PeopleIntent.CommitRemove(ada.id))
         advanceUntilIdle()
         // Vor der Weitergabe des Abbruchs das vorhandene Rollback bei Result.failure erhalten.
         assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
         assertEquals(ada.id, viewModel.stateFlow.value.restoredPersonId)
         assertTrue(repository.removed.isEmpty())
         expectNoEvents()
      }
   }

}
