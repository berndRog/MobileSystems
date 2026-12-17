package de.rogallab.mobile.validation.ui.people.create_detail

import android.app.Application
import android.util.Log
import androidx.lifecycle.viewModelScope
import de.rogallab.mobile.shared.domain.utilities.Alog
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_detail.EditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class PersonSaveValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val validator = PersonValidator(context)
   private val stringProvider = StringProvider(context)

   @Test
   fun invalidPerson_emitsValidationErrorWithoutWritingOrNavigating() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository()
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))

         viewModel.effects.test {
            viewModel.onIntent(PersonIntent.FirstNameChange("A"))
            viewModel.onIntent(PersonIntent.Save)
            advanceUntilIdle()

            val effect = awaitItem() as PersonEffect.ShowError
            assertTrue(effect.message.isNotEmpty())
            assertTrue(repository.created.isEmpty())
            assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun save_blocksDuplicateSaveAndCancel_thenEmitsOnlySaved() =
      runTest(mainDispatcherRule.testDispatcher) {
         val pending = CompletableDeferred<Result<Unit>>()
         var createCalls = 0
         val repository = object : IPersonRepository by FakePersonRepository() {
            override suspend fun create(person: Person): Result<Unit> {
               createCalls++
               return pending.await()
            }
         }
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

         viewModel.effects.test {
            viewModel.onIntent(PersonIntent.Save)
            viewModel.onIntent(PersonIntent.Save)
            viewModel.onIntent(PersonIntent.Cancel)
            assertEquals(EditorMode.Saving, viewModel.stateFlow.value.mode)
            runCurrent()
            assertEquals(1, createCalls)
            expectNoEvents()

            pending.complete(Result.success(Unit))
            advanceUntilIdle()

            assertEquals(PersonEffect.Saved("Ada Lovelace"), awaitItem())
            viewModel.onIntent(PersonIntent.Cancel)
            viewModel.onIntent(PersonIntent.Save)
            advanceUntilIdle()
            assertEquals(1, createCalls)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun failedSave_emitsErrorAndAllowsCancelAfterwards() =
      runTest(mainDispatcherRule.testDispatcher) {
         val pending = CompletableDeferred<Result<Unit>>()
         val repository = object : IPersonRepository by FakePersonRepository() {
            override suspend fun create(person: Person): Result<Unit> = pending.await()
         }
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

         viewModel.effects.test {
            viewModel.onIntent(PersonIntent.Save)
            runCurrent()
            assertEquals(EditorMode.Saving, viewModel.stateFlow.value.mode)

            pending.complete(Result.failure(IllegalStateException("offline")))
            advanceUntilIdle()

            val error = awaitItem() as PersonEffect.ShowError
            assertEquals(stringProvider.getString(R.string.error_person_save), error.message)
            assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
            expectNoEvents()

            viewModel.onIntent(PersonIntent.Cancel)
            advanceUntilIdle()
            assertEquals(PersonEffect.Cancelled, awaitItem())
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun failedSaveResult_emitsErrorAndResetsSavingWithoutNavigation() =
      runTest(mainDispatcherRule.testDispatcher) {
         Alog.set(useAndroidLog = true)
         ShadowLog.clear()
         val repository = FakePersonRepository().apply {
            createResult = Result.failure(IllegalStateException("repository failure"))
         }
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

         viewModel.effects.test {
            viewModel.onIntent(PersonIntent.Save)
            assertEquals(EditorMode.Saving, viewModel.stateFlow.value.mode)
            advanceUntilIdle()

            assertTrue(awaitItem() is PersonEffect.ShowError)
            assertEquals(1, ShadowLog.getLogsForTag("<-PersonViewModel").count { it.type == Log.ERROR })
            assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun cancelBlocksSaveBeforeAnyoneConsumesTheEffect() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository()
      val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
      viewModel.onIntent(PersonIntent.Cancel)
      viewModel.onIntent(PersonIntent.Save)
      advanceUntilIdle()

      viewModel.effects.test {
         assertEquals(PersonEffect.Cancelled, awaitItem())
         assertTrue(repository.created.isEmpty())
         expectNoEvents()
      }
   }


   @Test
   fun cancelledLoad_isNotAStoredFailureOrMessage() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = object : IPersonRepository by FakePersonRepository() {
         override suspend fun findById(id: String): Result<Person?> =
            throw CancellationException("load cancelled")
      }
      val viewModel = PersonViewModel("p1", repository, stringProvider, validator, EffectDelegate(), AppTiming(0, 0))
      val loading = viewModel.viewModelScope.coroutineContext[Job]!!.children.single()
      viewModel.effects.test {
         advanceUntilIdle()

         assertTrue(loading.isCancelled)
         assertNull(viewModel.stateFlow.value.loadFailure)
         expectNoEvents()
      }
   }

}
