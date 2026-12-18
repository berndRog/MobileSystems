package de.rogallab.mobile.validation.ui.people.list

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.CompletableDeferred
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
class PeopleReadValidationTest {
   @get:Rule val main = MainDispatcherRule()
   private val store = ViewModelStore()
   private val ada = PersonListItem("p1", "Ada Lovelace", null, null, null)
   private val grace = PersonListItem("p2", "Grace Hopper", null, null, null)
   private val repository = FakePersonRepository()

   // Each read waits for its own gate. The test completes them in any order.
   private val gates = mutableListOf<CompletableDeferred<Result<List<PersonListItem>>>>()
   private val readModel = object : IPersonReadModel {
      override suspend fun selectSelectItems() =
         Result.success(emptyList<de.rogallab.mobile.domain.readmodels.PersonSelectItem>())

      override suspend fun selectListItems(): Result<List<PersonListItem>> =
         CompletableDeferred<Result<List<PersonListItem>>>().also { gates += it }.await()
   }

   private fun openList() = PeopleViewModel(
      readModel = readModel,
      repository = repository,
      strings = FakeStringProvider(),
      effectDelegate = EffectDelegate(),
   ).also { store.put("list", it) }

   @After fun close() = store.clear()

   @Test fun aNewReadReplacesTheRunningRead() = runTest(main.testDispatcher) {
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      list.onIntent(PeopleIntent.Read)
      runCurrent()

      gates[1].complete(Result.success(listOf(grace)))
      runCurrent()
      // The cancelled first read must not overwrite the newer result.
      gates[0].complete(Result.failure(IllegalStateException("late failure")))
      runCurrent()

      assertEquals(listOf(grace), list.stateFlow.value.listItems)
      assertNull(list.stateFlow.value.loadFailure)
      assertFalse(list.stateFlow.value.isLoading)
   }

   @Test fun theListStaysInTheStateDuringReloadAndAfterAFailure() = runTest(main.testDispatcher) {
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      gates[0].complete(Result.success(listOf(ada)))
      runCurrent()

      list.onIntent(PeopleIntent.Read)
      assertTrue(list.stateFlow.value.isLoading)
      assertEquals(listOf(ada), list.stateFlow.value.listItems)

      runCurrent()
      gates[1].complete(Result.failure(IllegalStateException("offline")))
      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(ada), list.stateFlow.value.listItems)
   }

   @Test fun aFailedReloadAfterDeleteIsALoadFailure() = runTest(main.testDispatcher) {
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      gates[0].complete(Result.success(listOf(ada, grace)))
      runCurrent()

      list.effects.test {
         list.onIntent(PeopleIntent.ConfirmRemove(ada.id))
         runCurrent()
         gates[1].complete(Result.failure(IllegalStateException("offline")))
         runCurrent()

         // The delete succeeded. Only the success message appears.
         assertTrue(awaitItem() is PeopleEffect.ShowMessage)
         expectNoEvents()
      }
      assertEquals(listOf(ada.id), repository.removed)
      assertNotNull(list.stateFlow.value.loadFailure)
   }

   @Test fun retryKeepsTheFailureAndStartsOnlyOneReadUntilSuccess() = runTest(main.testDispatcher) {
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      gates[0].complete(Result.failure(IllegalStateException("offline")))
      runCurrent()
      val failure = list.stateFlow.value.loadFailure
      assertNotNull(failure)

      list.onIntent(PeopleIntent.RetryLoad)
      assertTrue(list.stateFlow.value.isLoading)
      assertEquals(failure, list.stateFlow.value.loadFailure)
      list.onIntent(PeopleIntent.RetryLoad)
      runCurrent()
      assertEquals(2, gates.size)
      assertEquals(failure, list.stateFlow.value.loadFailure)

      gates[1].complete(Result.success(listOf(grace)))
      runCurrent()
      assertFalse(list.stateFlow.value.isLoading)
      assertNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(grace), list.stateFlow.value.listItems)
   }

   @Test fun failedRetryReplacesTheMessageAndKeepsThePreviousRows() = runTest(main.testDispatcher) {
      val list = openList()
      list.onIntent(PeopleIntent.Read)
      runCurrent()
      gates[0].complete(Result.success(listOf(ada)))
      runCurrent()

      list.onIntent(PeopleIntent.Read)
      runCurrent()
      gates[1].complete(Result.failure(IllegalStateException("first failure")))
      runCurrent()
      val firstFailure = list.stateFlow.value.loadFailure
      assertNotNull(firstFailure)

      list.onIntent(PeopleIntent.RetryLoad)
      assertTrue(list.stateFlow.value.isLoading)
      assertEquals(firstFailure, list.stateFlow.value.loadFailure)
      assertEquals(listOf(ada), list.stateFlow.value.listItems)
      runCurrent()
      gates[2].complete(Result.failure(
         de.rogallab.mobile.shared.data.network.NetworkTimeoutException("timeout"),
      ))
      runCurrent()
      assertFalse(list.stateFlow.value.isLoading)
      assertNotNull(list.stateFlow.value.loadFailure)
      assertTrue(firstFailure != list.stateFlow.value.loadFailure)
      assertEquals(listOf(ada), list.stateFlow.value.listItems)
   }
}
