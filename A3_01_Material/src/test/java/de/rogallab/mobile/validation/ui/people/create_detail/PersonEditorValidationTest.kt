package de.rogallab.mobile.validation.ui.people.create_detail

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_detail.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonEditorValidationTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val validator = PersonValidator(context)
   private val strings = StringProvider(context)
   private val original = Person(
      id = "person-1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = null,
      phone = "0511 123",
      imagePath = "ada.jpg",
   )

   private fun editor(
      id: String? = null,
      repository: IPersonRepository,
   ) = PersonViewModel(id, repository, strings, validator)

   private fun enterNames(vm: PersonViewModel) {
      vm.onIntent(PersonIntent.FirstNameChange("Ada"))
      vm.onIntent(PersonIntent.LastNameChange("Lovelace"))
   }

   @Test fun consecutiveCreatesUseDifferentIdsAndClearAllFields() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository()
         val vm = editor(repository = repository)
         val firstId = vm.stateFlow.value.form.id
         repeat(2) {
            enterNames(vm)
            vm.onIntent(PersonIntent.EmailChange("ada@example.org"))
            vm.onIntent(PersonIntent.Save)
            advanceUntilIdle()
            val next = vm.stateFlow.value
            assertEquals(PersonUiState(form = PersonForm(id = next.form.id)), next)
         }
         assertEquals(firstId, repository.created.first().id)
         assertEquals(2, repository.created.map { it.id }.toSet().size)
         assertTrue(repository.updated.isEmpty())
      }

   @Test fun repeatedUpdatesKeepIdentityAndImagePath() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply { findResult = Result.success(original) }
         val vm = editor(original.id, repository)
         advanceUntilIdle()
         for (phone in listOf("0511 456", "0511 789")) {
            vm.onIntent(PersonIntent.PhoneChange(phone))
            vm.onIntent(PersonIntent.Save)
            advanceUntilIdle()
            val expected = original.copy(phone = phone)
            assertEquals(expected, repository.updated.last())
            assertEquals(expected.toPersonForm(), vm.stateFlow.value.form)
            assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
         }
         assertEquals(2, repository.updated.size)
         assertTrue(repository.created.isEmpty())
      }

   @Test fun cancelUpdateReloadsStoredValuesWithoutWriting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply { findResult = Result.success(original) }
         val vm = editor(original.id, repository)
         advanceUntilIdle()
         vm.onIntent(PersonIntent.FirstNameChange("Changed"))
         vm.onIntent(PersonIntent.EmailChange("unfinished"))
         vm.onIntent(PersonIntent.Cancel)
         assertEquals(EditorMode.Loading, vm.stateFlow.value.mode)
         advanceUntilIdle()
         assertEquals(original.toPersonForm(), vm.stateFlow.value.form)
         assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
      }

   @Test fun cancelCreateClearsTheWholeFormWithoutWriting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository()
         val vm = editor(repository = repository)
         enterNames(vm)
         vm.onIntent(PersonIntent.EmailChange("unfinished"))
         vm.onIntent(PersonIntent.PhoneChange("0511 123"))
         vm.onIntent(PersonIntent.Cancel)
         advanceUntilIdle()
         val current = vm.stateFlow.value
         assertEquals(PersonUiState(form = PersonForm(id = current.form.id)), current)
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
      }

   @Test fun failedSaveKeepsTheNormalizedFormAndAllowsRetry() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            createResult = Result.failure(IllegalStateException("write failed"))
         }
         val vm = editor(repository = repository)
         enterNames(vm)
         val form = vm.stateFlow.value.form
         vm.onIntent(PersonIntent.Save)
         advanceUntilIdle()
         assertEquals(form, vm.stateFlow.value.form)
         assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
         assertTrue(repository.created.isEmpty())
         repository.createResult = Result.success(Unit)
         vm.onIntent(PersonIntent.Save)
         advanceUntilIdle()
         assertEquals(form.toPerson(), repository.created.single())
      }

   @Test fun savingBlocksDuplicateWriteAndCancel() =
      runTest(mainDispatcherRule.testDispatcher) {
         val source = FakePersonRepository()
         val gate = CompletableDeferred<Result<Unit>>()
         var writes = 0
         val repository = object : IPersonRepository by source {
            override suspend fun create(person: Person): Result<Unit> {
               writes++
               return gate.await()
            }
         }
         val vm = editor(repository = repository)
         enterNames(vm)
         val form = vm.stateFlow.value.form
         vm.onIntent(PersonIntent.Save)
         vm.onIntent(PersonIntent.Save)
         vm.onIntent(PersonIntent.Cancel)
         vm.onIntent(PersonIntent.FirstNameChange("Ignored"))
         runCurrent()
         assertEquals(1, writes)
         assertEquals(EditorMode.Saving, vm.stateFlow.value.mode)
         assertEquals(form, vm.stateFlow.value.form)
         gate.complete(Result.success(Unit))
         advanceUntilIdle()
         assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
      }

   @Test fun loadFailureStaysVisibleUntilRetrySucceeds() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.failure(IllegalStateException("load failed"))
         }
         val vm = editor(original.id, repository)
         advanceUntilIdle()
         assertEquals(EditorMode.LoadFailed, vm.stateFlow.value.mode)
         assertTrue(vm.stateFlow.value.loadFailure is PersonLoadFailure.Failed)
         vm.onIntent(PersonIntent.Save)
         assertTrue(repository.updated.isEmpty())
         repository.findResult = Result.success(original)
         vm.onIntent(PersonIntent.RetryLoad)
         assertEquals(EditorMode.Loading, vm.stateFlow.value.mode)
         assertNull(vm.stateFlow.value.loadFailure)
         advanceUntilIdle()
         assertEquals(original.toPersonForm(), vm.stateFlow.value.form)
         assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
      }

   @Test fun missingPersonCannotBeSaved() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository()
         val vm = editor("missing", repository)
         advanceUntilIdle()
         assertEquals(EditorMode.LoadFailed, vm.stateFlow.value.mode)
         assertTrue(vm.stateFlow.value.loadFailure is PersonLoadFailure.NotFound)
         enterNames(vm)
         vm.onIntent(PersonIntent.Save)
         advanceUntilIdle()
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
      }
}
