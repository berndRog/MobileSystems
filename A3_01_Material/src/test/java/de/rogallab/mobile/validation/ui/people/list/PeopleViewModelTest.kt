package de.rogallab.mobile.validation.ui.people.list

import de.rogallab.mobile.AppTiming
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
   private val _strings = object : IStringProvider {
      override fun getString(resId: Int, vararg args: Any) = "text-$resId"
   }
   private val _ada = Person(id = "person-1", firstName = "Ada", lastName = "Lovelace")

   @Test fun listKeepsObservingNewRepositoryValues() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada))
         val vm = PeopleViewModel(repository, _strings, AppTiming(0, 0))
         advanceUntilIdle()
         assertEquals(listOf(_ada), vm.stateFlow.value.people)
         repository.peopleFlow.value = Result.success(listOf(_ada.copy(phone = "123")))
         advanceUntilIdle()
         assertEquals(listOf(_ada.copy(phone = "123")), vm.stateFlow.value.people)
      }

   @Test fun deleteUpdatesTheObservedList() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada))
         val vm = PeopleViewModel(repository, _strings, AppTiming(0, 0))
         advanceUntilIdle()
         vm.onIntent(PeopleIntent.Remove(_ada.id))
         advanceUntilIdle()
         assertEquals(listOf(_ada.id), repository.removed)
         assertTrue(vm.stateFlow.value.people.isEmpty())
      }

   @Test fun failedDeleteKeepsThePerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository(listOf(_ada)).apply {
            removeResult = Result.failure(IllegalStateException("delete failed"))
         }
         val vm = PeopleViewModel(repository, _strings, AppTiming(0, 0))
         advanceUntilIdle()
         vm.onIntent(PeopleIntent.Remove(_ada.id))
         advanceUntilIdle()
         assertEquals(listOf(_ada), vm.stateFlow.value.people)
         assertTrue(repository.removed.isEmpty())
      }

   @Test fun observationFailureIsVisibleAndRetryRestartsTheFlow() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            peopleFlow.value = Result.failure(IllegalStateException("read failed"))
         }
         val vm = PeopleViewModel(repository, _strings, AppTiming(0, 0))
         advanceUntilIdle()
         assertNotNull(vm.stateFlow.value.loadFailure)
         assertFalse(vm.stateFlow.value.isLoading)
         repository.peopleFlow.value = Result.success(listOf(_ada))
         vm.onIntent(PeopleIntent.RetryLoad)
         advanceUntilIdle()
         assertEquals(listOf(_ada), vm.stateFlow.value.people)
         assertNull(vm.stateFlow.value.loadFailure)
      }
}
