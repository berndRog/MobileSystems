package de.rogallab.mobile.ui.people.list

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleListCourseTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val _strings = FakeStringProvider()

   @Test
   fun successfulLoad_keepsObservingLaterPeopleUpdates() = runTest(mainDispatcherRule.testDispatcher) {
      val ada = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      val grace = Person(firstName = "Grace", lastName = "Hopper", id = "person-2")
      val repository = FakePersonRepository(listOf(ada))
      val viewModel = PeopleViewModel(repository, _strings, EffectDelegate(), AppTiming(0, 0))

      assertTrue(viewModel.stateFlow.value.isLoading)
      advanceUntilIdle()
      assertEquals(listOf(ada), viewModel.stateFlow.value.people)
      assertNull(viewModel.stateFlow.value.loadFailure)
      assertFalse(viewModel.stateFlow.value.isLoading)

      repository.peopleFlow.value = Result.success(listOf(ada, grace))
      advanceUntilIdle()
      assertEquals(listOf(ada, grace), viewModel.stateFlow.value.people)
   }

   @Test
   fun emptyList_isASuccessfulLoad() = runTest(mainDispatcherRule.testDispatcher) {
      val viewModel = PeopleViewModel(FakePersonRepository(), _strings, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertTrue(viewModel.stateFlow.value.people.isEmpty())
      assertNull(viewModel.stateFlow.value.loadFailure)
      assertFalse(viewModel.stateFlow.value.isLoading)
   }
}
