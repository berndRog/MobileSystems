package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModelStore
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleListCourseTest {
   @get:Rule val main = MainDispatcherRule()
   private val store = ViewModelStore()
   private val ada = PersonListItem("p1", "Ada Lovelace", null, null, null)
   private var response: Result<List<PersonListItem>> = Result.success(listOf(ada))
   private var reads = 0
   private val readModel = object : IPersonReadModel {
      override suspend fun selectSelectItems() =
         Result.success(emptyList<de.rogallab.mobile.domain.readmodels.PersonSelectItem>())

      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         reads++
         return response
      }
   }

   private fun openList() = PeopleViewModel(
      readModel = readModel,
      repository = FakePersonRepository(),
      strings = FakeStringProvider(),
      effectDelegate = EffectDelegate(),
   ).also { store.put("list", it) }

   @After fun close() = store.clear()

   @Test fun readsTheListWhenRequested() = runTest(main.testDispatcher) {
      val list = openList()
      runCurrent()
      // The ViewModel waits for the Read intent of the adapter.
      assertEquals(0, reads)

      list.onIntent(PeopleIntent.Read)
      assertTrue(list.stateFlow.value.isLoading)
      runCurrent()

      assertEquals(listOf(ada), list.stateFlow.value.listItems)
      assertFalse(list.stateFlow.value.isLoading)
   }

   @Test fun retryReadsAgainAfterAFailure() = runTest(main.testDispatcher) {
      response = Result.failure(IllegalStateException("offline"))
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)

      response = Result.success(listOf(ada))
      list.onIntent(PeopleIntent.RetryLoad)
      runCurrent()

      assertNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(ada), list.stateFlow.value.listItems)
      assertEquals(2, reads)
   }
}
