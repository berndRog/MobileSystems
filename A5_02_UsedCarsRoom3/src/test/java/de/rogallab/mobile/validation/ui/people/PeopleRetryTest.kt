package de.rogallab.mobile.validation.ui.people

import androidx.lifecycle.ViewModelStore
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleRetryTest {
   @get:Rule val main = MainDispatcherRule()
   private val _store = ViewModelStore()

   @After fun close() = _store.clear()

   @Test fun retryStartsACollectionThatContinuesToObserveUpdates() = runTest(main.testDispatcher) {
      val updates = MutableStateFlow(Result.success(emptyList<PersonListItem>()))
      var collections = 0
      val readModel = object : IPersonReadModel {
         override fun observeListItems(): Flow<Result<List<PersonListItem>>> = flow {
            if (++collections == 1) emit(Result.failure(IllegalStateException("offline")))
            else emitAll(updates)
         }

         override fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>> =
            flowOf(Result.success(emptyList()))
      }
      val list = PeopleViewModel(
         _readModel = readModel,
         _repository = FakePersonRepository(),
         _strings = FakeStringProvider(),
         effectDelegate = EffectDelegate(),
         _timing = AppTiming(delayRead = 0, delayWrite = 0),
      ).also { _store.put("list", it) }

      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)
      list.onIntent(PeopleIntent.RetryLoad)
      runCurrent()
      assertNull(list.stateFlow.value.loadFailure)

      val item = PersonListItem("p1", "Ada Lovelace", null, null, null)
      updates.value = Result.success(listOf(item))
      runCurrent()
      assertEquals(listOf(item), list.stateFlow.value.listItems)
      assertEquals(2, collections)
   }
}
