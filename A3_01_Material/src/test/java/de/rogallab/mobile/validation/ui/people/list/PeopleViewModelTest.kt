package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val strings = object : IStringProvider {
      override fun getString(resId: Int, vararg args: Any) = "text-$resId"
   }
   private val ada = Person(id = "person-1", firstName = "Ada", lastName = "Lovelace")

   @Test fun listKeepsObservingNewRepositoryValues() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(ada))
         val vm = PeopleViewModel(repository, strings)
         advanceUntilIdle()
         assertEquals(listOf(ada), vm.stateFlow.value.people)
         repository.peopleFlow.value = Result.success(listOf(ada.copy(phone = "123")))
         advanceUntilIdle()
         assertEquals(listOf(ada.copy(phone = "123")), vm.stateFlow.value.people)
      }

   @Test fun deleteUpdatesTheObservedList() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(ada))
         val vm = PeopleViewModel(repository, strings)
         advanceUntilIdle()
         vm.onIntent(PeopleIntent.Remove(ada.id))
         advanceUntilIdle()
         assertEquals(listOf(ada.id), repository.removed)
         assertTrue(vm.stateFlow.value.people.isEmpty())
      }

   @Test fun failedDeleteKeepsThePerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(ada)).apply {
            removeResult = Result.failure(IllegalStateException("delete failed"))
         }
         val vm = PeopleViewModel(repository, strings)
         advanceUntilIdle()
         vm.onIntent(PeopleIntent.Remove(ada.id))
         advanceUntilIdle()
         assertEquals(listOf(ada), vm.stateFlow.value.people)
         assertTrue(repository.removed.isEmpty())
      }

   @Test fun observationFailureIsVisibleAndRetryRestartsTheFlow() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            peopleFlow.value = Result.failure(IllegalStateException("read failed"))
         }
         val vm = PeopleViewModel(repository, strings)
         advanceUntilIdle()
         assertNotNull(vm.stateFlow.value.loadFailure)
         assertFalse(vm.stateFlow.value.isLoading)
         repository.peopleFlow.value = Result.success(listOf(ada))
         vm.onIntent(PeopleIntent.RetryLoad)
         advanceUntilIdle()
         assertEquals(listOf(ada), vm.stateFlow.value.people)
         assertNull(vm.stateFlow.value.loadFailure)
      }
}
