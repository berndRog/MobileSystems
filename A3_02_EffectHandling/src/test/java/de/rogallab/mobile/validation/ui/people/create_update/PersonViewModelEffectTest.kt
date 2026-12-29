package de.rogallab.mobile.validation.ui.people.create_update

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.toPersonForm

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
)
class PersonViewModelEffectTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _repository = FakePersonRepository()
   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _validator = PersonValidator(_context)
   private val _stringProvider = StringProvider(_context)

   @Test
   fun save_invalidPersonEmitsErrorString() = runTest(mainDispatcherRule.testDispatcher) {
      val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))

      viewModel.effects.test {
         viewModel.onIntent(PersonIntent.FirstNameChange("A"))
         viewModel.onIntent(PersonIntent.Save)
         advanceUntilIdle()

         val effect = awaitItem() as PersonEffect.ShowError
         assertTrue(effect.message.isNotEmpty())
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun save_repositoryFailureEmitsErrorWithoutNavigateBack() = runTest(mainDispatcherRule.testDispatcher) {
      _repository.createResult = Result.failure(IllegalStateException("write failed"))
      Alog.set(useAndroidLog = true)
      ShadowLog.clear()
      val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

      viewModel.effects.test {
         viewModel.onIntent(PersonIntent.Save)
         advanceUntilIdle()

         val error = awaitItem() as PersonEffect.ShowError
         assertEquals(_stringProvider.getString(R.string.error_person_save), error.message)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
         assertEquals(1, ShadowLog.getLogsForTag("<-PersonViewModel").count { it.type == Log.ERROR })
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun successfulLoadStoresPersonWithoutTestMessage() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      _repository.findResult = Result.success(person)
      val viewModel = PersonViewModel("person-1", _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))

      viewModel.effects.test {
         advanceUntilIdle()
         assertEquals(person.toPersonForm(), viewModel.stateFlow.value.form)
         assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun missingExistingPersonCannotBeSavedButCanRetry() = runTest(mainDispatcherRule.testDispatcher) {
      _repository.findResult = Result.success(null)

      val viewModel = PersonViewModel("missing", _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))

      viewModel.effects.test {
         advanceUntilIdle()
         assertEquals(PersonLoadFailure.NotFound(_stringProvider.getString(R.string.error_person_not_found)),
            (viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure)
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
         viewModel.onIntent(PersonIntent.Save)
         advanceUntilIdle()
         assertTrue(_repository.updated.isEmpty())
         val person = Person(firstName = "Ada", lastName = "Lovelace", id = "missing")
         _repository.findResult = Result.success(person)
         viewModel.onIntent(PersonIntent.RetryLoad)
         advanceUntilIdle()
         assertEquals(person.toPersonForm(), viewModel.stateFlow.value.form)
         assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun repositoryLoadFailureCanBeRetried() = runTest(mainDispatcherRule.testDispatcher) {
      _repository.findResult = Result.failure(IllegalStateException("offline"))
      val viewModel = PersonViewModel("person-1", _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertEquals(PersonLoadFailure.Failed(_stringProvider.getString(R.string.error_person_load)),
         (viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure)
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Loading)

      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      _repository.findResult = Result.success(person)
      viewModel.onIntent(PersonIntent.RetryLoad)
      assertTrue(viewModel.stateFlow.value.mode == EditorMode.Loading)
      viewModel.onIntent(PersonIntent.RetryLoad)
      advanceUntilIdle()

      assertEquals(person.toPersonForm(), viewModel.stateFlow.value.form)
      assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
   }

   @Test
   fun resultLoadFailureBecomesPersistentFailure() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository().apply {
         findResult = Result.failure(IllegalStateException("load failed"))
      }
      val viewModel = PersonViewModel("person-1", repository,
         _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertEquals(PersonLoadFailure.Failed(_stringProvider.getString(R.string.error_person_load)),
         (viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure)
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Loading)
   }

   @Test
   fun saveAndCancelAreBlockedUntilWriteCompletes() = runTest(mainDispatcherRule.testDispatcher) {
      val pending = CompletableDeferred<Result<Unit>>()
      var createCalls = 0
      val source = FakePersonRepository()
      val waitingRepository = object : IPersonRepository by source {
         override suspend fun create(person: Person): Result<Unit> {
            createCalls++
            return pending.await()
         }
      }
      val viewModel = PersonViewModel(null, waitingRepository,
         _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

      viewModel.effects.test {
         viewModel.onIntent(PersonIntent.Save)
         viewModel.onIntent(PersonIntent.Save)
         viewModel.onIntent(PersonIntent.Cancel)
         assertTrue(viewModel.stateFlow.value.mode == EditorMode.Saving)
         assertEquals("Ada", viewModel.stateFlow.value.form.firstName)
         runCurrent()
         assertEquals(1, createCalls)
         val saving = viewModel.stateFlow.value
         viewModel.onIntent(PersonIntent.Cancel)
         runCurrent()
         assertEquals(saving, viewModel.stateFlow.value)
         assertEquals(1, createCalls)
         assertTrue(source.created.isEmpty())
         assertTrue(source.updated.isEmpty())
         assertTrue(source.removed.isEmpty())
         expectNoEvents()

         pending.complete(Result.success(Unit))
         advanceUntilIdle()
         assertTrue(awaitItem() is PersonEffect.ShowMessage)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }

   @Test
   fun resultSaveFailureEmitsErrorAndResetsSaving() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository().apply {
         createResult = Result.failure(IllegalStateException("write failed"))
      }
      val viewModel = PersonViewModel(null, repository,
         _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

      viewModel.effects.test {
         viewModel.onIntent(PersonIntent.Save)
         assertTrue(viewModel.stateFlow.value.mode == EditorMode.Saving)
         advanceUntilIdle()

         val error = awaitItem() as PersonEffect.ShowError
         assertEquals(_stringProvider.getString(R.string.error_person_save), error.message)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
         expectNoEvents()
         cancelAndIgnoreRemainingEvents()
      }
   }
   @Test
   fun clearedScope_doesNotWriteOrEmit() =
      runTest(mainDispatcherRule.testDispatcher) {
         for (clearBeforeSave in listOf(false, true)) {
            val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
            val store = ViewModelStore().also { it.put("person", viewModel) }
            viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
            viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
            viewModel.effects.test {
               if (clearBeforeSave) store.clear()
               viewModel.onIntent(PersonIntent.Save)
               store.clear()
               advanceUntilIdle()
               assertTrue(_repository.created.isEmpty())
               expectNoEvents()
            }
         }
      }

   @Test
   fun cancelledLoad_isNotAStoredFailureOrMessage() =
      runTest(mainDispatcherRule.testDispatcher) {
         val source = object : IPersonRepository by _repository {
            override suspend fun findById(id: String): Result<Person?> {
               throw CancellationException("load cancelled")
            }
         }
         val viewModel = PersonViewModel("p1", source, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
         val store = ViewModelStore().also { it.put("person", viewModel) }
         val loading = viewModel.viewModelScope.coroutineContext[Job]!!.children.single()
         try {
            viewModel.effects.test {
               advanceUntilIdle()
               assertTrue(loading.isCancelled)
               assertEquals(EditorMode.Loading, viewModel.stateFlow.value.mode)
               expectNoEvents()
            }
         } finally {
            store.clear()
         }
      }

   @Test
   fun existingEditorCanSaveAgainWithTheSameIdAndImagePath() =
      runTest(mainDispatcherRule.testDispatcher) {
         val original = Person(
            id = "person-1",
            firstName = "Ada",
            lastName = "Lovelace",
            email = null,
            imagePath = "ada.jpg",
         )
         _repository.findResult = Result.success(original)
         val viewModel = PersonViewModel(original.id, _repository, _stringProvider, _validator, EffectDelegate(), AppTiming(0, 0))
         advanceUntilIdle()

         viewModel.effects.test {
            for (phone in listOf("0511 123", "0511 456")) {
               viewModel.onIntent(PersonIntent.PhoneChange(phone))
               viewModel.onIntent(PersonIntent.Save)
               advanceUntilIdle()

               assertEquals(
                  PersonEffect.ShowMessage(_stringProvider.getString(R.string.message_person_saved, original.fullName)),
                  awaitItem(),
               )
               assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
               val expected = original.copy(phone = phone)
               assertEquals(expected, _repository.updated.last())
               assertEquals(expected.toPersonForm(), viewModel.stateFlow.value.form)
            }
            assertEquals(2, _repository.updated.size)
            assertTrue(_repository.created.isEmpty())
            expectNoEvents()
         }
      }
}
