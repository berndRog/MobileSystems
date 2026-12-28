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
   private val _store = ViewModelStore()
   private val _ada = PersonListItem("p1", "Ada Lovelace", null, null, null)
   private var _response: Result<List<PersonListItem>> = Result.success(listOf(_ada))
   private var _reads = 0
   private val _readModel = object : IPersonReadModel {
      override suspend fun selectSelectItems() =
         Result.success(emptyList<de.rogallab.mobile.domain.readmodels.PersonSelectItem>())

      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         _reads++
         return _response
      }
   }

   private fun openList() = PeopleViewModel(
      _readModel = _readModel,
      _repository = FakePersonRepository(),
      _strings = FakeStringProvider(),
      effectDelegate = EffectDelegate(),
   ).also { _store.put("list", it) }

   @After fun close() = _store.clear()

   @Test fun readsTheListWhenRequested() = runTest(main.testDispatcher) {
      val list = openList()
      runCurrent()
      // The ViewModel waits for the Read intent of the adapter.
      assertEquals(0, _reads)

      list.onIntent(PeopleIntent.Read)
      assertTrue(list.stateFlow.value.isLoading)
      runCurrent()

      assertEquals(listOf(_ada), list.stateFlow.value.listItems)
      assertFalse(list.stateFlow.value.isLoading)
   }

   @Test fun retryReadsAgainAfterAFailure() = runTest(main.testDispatcher) {
      _response = Result.failure(IllegalStateException("offline"))
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)

      _response = Result.success(listOf(_ada))
      list.onIntent(PeopleIntent.RetryLoad)
      runCurrent()

      assertNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(_ada), list.stateFlow.value.listItems)
      assertEquals(2, _reads)
   }
}
