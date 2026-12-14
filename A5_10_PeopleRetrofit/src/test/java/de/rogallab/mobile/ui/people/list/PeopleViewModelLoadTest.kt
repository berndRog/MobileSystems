package de.rogallab.mobile.ui.people.list

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelLoadTest {
   @get:Rule val rule = MainDispatcherRule()
   private val store = ViewModelStore()
   private val item = PersonListItem("p1", "Ada Lovelace", null, null, null)
   private var calls = 0
   private var read: suspend () -> Result<List<PersonListItem>> = { Result.success(listOf(item)) }
   private val model = object : IPersonReadModel {
      override suspend fun selectListItems(): Result<List<PersonListItem>> {
         calls++
         return read()
      }
   }

   private fun create() = PeopleViewModel(
      _readModel = model,
      _personUcDelete = PersonUcDelete(FakePersonRepository(), FakeImageFileStorage()),
      _stringProvider = FakeStringProvider(),
      _effectDelegate = EffectDelegate(),

   ).also { store.put("people", it) }

   @After fun tearDown() { store.clear() }

   @Test fun constructorDoesNotRead_andIntentSetsLoadingUntilResponse() = runTest(rule.testDispatcher) {
      val gate = CompletableDeferred<Result<List<PersonListItem>>>()
      read = { gate.await() }
      val vm = create()
      runCurrent()
      assertEquals(0, calls)
      vm.onIntent(PeopleIntent.Read)
      assertTrue(vm.stateFlow.value.isLoading)
      runCurrent()
      assertEquals(1, calls)
      gate.complete(Result.success(listOf(item)))
      runCurrent()
      assertEquals(listOf(item), vm.stateFlow.value.listItems)
      assertFalse(vm.stateFlow.value.isLoading)
   }

   @Test fun emptySuccessClearsThePreviousList() = runTest(rule.testDispatcher) {
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      read = { Result.success(emptyList()) }
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      assertTrue(vm.stateFlow.value.listItems.isEmpty())
      assertNull(vm.stateFlow.value.loadFailure)
      assertFalse(vm.stateFlow.value.isLoading)
   }

   @Test fun resultAndThrownFailuresRetainItems_andRetryReadsAgain() = runTest(rule.testDispatcher) {
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      for (throws in listOf(false, true)) {
         read = {
            if (throws) throw IllegalStateException("offline")
            Result.failure(IllegalStateException("offline"))
         }
         vm.onIntent(PeopleIntent.Read)
         runCurrent()
         assertEquals(listOf(item), vm.stateFlow.value.listItems)
         assertNotNull(vm.stateFlow.value.loadFailure)
         assertFalse(vm.stateFlow.value.isLoading)
      }
      read = { Result.success(listOf(item.copy(fullName = "New"))) }
      vm.onIntent(PeopleIntent.RetryLoad)
      runCurrent()
      assertEquals("New", vm.stateFlow.value.listItems.single().fullName)
      assertNull(vm.stateFlow.value.loadFailure)
      assertEquals(4, calls)
   }

   @Test fun latestReadWins_evenWhenOldReadIgnoresCancellation() = runTest(rule.testDispatcher) {
      val old = CompletableDeferred<Result<List<PersonListItem>>>()
      val current = CompletableDeferred<Result<List<PersonListItem>>>()
      read = { withContext(NonCancellable) { old.await() } }
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      read = { current.await() }
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      assertEquals(2, calls)
      old.complete(Result.success(listOf(item.copy(fullName = "Obsolete"))))
      runCurrent()
      assertTrue(vm.stateFlow.value.isLoading)
      assertTrue(vm.stateFlow.value.listItems.isEmpty())
      current.complete(Result.success(listOf(item.copy(fullName = "Current"))))
      runCurrent()
      assertEquals("Current", vm.stateFlow.value.listItems.single().fullName)
      assertFalse(vm.stateFlow.value.isLoading)
   }

   @Test fun lateFailureDoesNotReplaceNewSuccess() = runTest(rule.testDispatcher) {
      val gate = CompletableDeferred<Unit>()
      read = { withContext(NonCancellable) { gate.await() }; Result.failure(IllegalStateException("old")) }
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      read = { Result.success(listOf(item)) }
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      gate.complete(Unit)
      runCurrent()
      assertNull(vm.stateFlow.value.loadFailure)
      assertEquals(listOf(item), vm.stateFlow.value.listItems)
   }

   @Test fun cancellationResultsAndThrownCancellation_areNotFailuresOrEffects() = runTest(rule.testDispatcher) {
      val vm = create()
      vm.effects.test {
         for (throws in listOf(false, true)) {
            read = {
               if (throws) throw CancellationException("cancelled")
               Result.failure(CancellationException("cancelled"))
            }
            vm.onIntent(PeopleIntent.Read)
            runCurrent()
            assertNull(vm.stateFlow.value.loadFailure)
            assertFalse(vm.stateFlow.value.isLoading)
            expectNoEvents()
         }
      }
   }

   @Test fun deactivationAndClearingCancelTheRead_andResetLoading() = runTest(rule.testDispatcher) {
      var cancelled = 0
      read = {
         try {
            awaitCancellation()
         }
         finally {
            cancelled++
         }
      }
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      vm.onIntent(PeopleIntent.CancelRead)
      runCurrent()
      assertEquals(1, cancelled)
      assertFalse(vm.stateFlow.value.isLoading)
      vm.onIntent(PeopleIntent.Read)
      runCurrent()
      store.clear()
      runCurrent()
      assertEquals(2, cancelled)
      assertFalse(vm.stateFlow.value.isLoading)
      assertNull(vm.stateFlow.value.loadFailure)
   }

   @Test fun clearingBeforeDispatchDoesNotLeaveLoadingSet() = runTest(rule.testDispatcher) {
      val vm = create()
      vm.onIntent(PeopleIntent.Read)
      store.clear()
      runCurrent()
      assertEquals(0, calls)
      assertFalse(vm.stateFlow.value.isLoading)
   }
}
