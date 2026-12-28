package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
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
class PeopleRetryTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val _strings = FakeStringProvider()

   @Test
   fun failedResult_staysVisibleUntilRetrySucceeds() = runTest(mainDispatcherRule.testDispatcher) {
      val ada = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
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
      val viewModel = PeopleViewModel(repository, _strings, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertEquals(_strings.getString(R.string.error_people_observe), viewModel.stateFlow.value.loadFailure)
      assertFalse(viewModel.stateFlow.value.isLoading)
      assertEquals(1, observations)

      // A new repository value must not silently clear a failed attempt.
      source.peopleFlow.value = Result.success(listOf(ada))
      advanceUntilIdle()
      assertEquals(_strings.getString(R.string.error_people_observe), viewModel.stateFlow.value.loadFailure)
      assertTrue(viewModel.stateFlow.value.people.isEmpty())

      viewModel.onIntent(PeopleIntent.RetryLoad)
      assertTrue(viewModel.stateFlow.value.isLoading)
      assertNull(viewModel.stateFlow.value.loadFailure)
      viewModel.onIntent(PeopleIntent.RetryLoad)
      advanceUntilIdle()

      assertEquals(2, observations)
      assertEquals(listOf(ada), viewModel.stateFlow.value.people)
      assertNull(viewModel.stateFlow.value.loadFailure)
      assertFalse(viewModel.stateFlow.value.isLoading)
   }

   @Test
   fun retryDuringInitialLoading_doesNotStartAnotherObservation() = runTest(mainDispatcherRule.testDispatcher) {
      val source = FakePersonRepository()
      var observations = 0
      val repository = object : IPersonRepository by source {
         override fun observeAll(): Flow<Result<List<Person>>> {
            observations++
            return source.peopleFlow
         }
      }
      val viewModel = PeopleViewModel(repository, _strings, EffectDelegate(), AppTiming(0, 0))

      viewModel.onIntent(PeopleIntent.RetryLoad)
      viewModel.onIntent(PeopleIntent.RetryLoad)
      assertTrue(viewModel.stateFlow.value.isLoading)
      advanceUntilIdle()

      assertEquals(1, observations)
      assertFalse(viewModel.stateFlow.value.isLoading)
   }
}
