package de.rogallab.mobile.validation.ui.people.create_update

import android.app.Application
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.toPersonForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonLoadFailureTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   private val _strings = FakeStringProvider()
   private val _validator = PersonValidator(ApplicationProvider.getApplicationContext())

   @Test
   fun missingPerson_staysVisibleAndCannotBeSaved() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository()
      val viewModel = PersonViewModel("missing", repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertEquals(
         _strings.getString(R.string.error_person_not_found),
         ((viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure as PersonLoadFailure.NotFound).message,
      )
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Loading)

      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
      viewModel.onIntent(PersonIntent.Save)
      viewModel.onIntent(PersonIntent.RetryLoad)
      advanceUntilIdle()
      assertTrue(repository.updated.isEmpty())
      assertTrue((viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure is PersonLoadFailure.NotFound)
   }

   @Test
   fun repositoryFailure_staysVisibleAndPreventsSave() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository().apply {
         findResult = Result.failure(IllegalStateException("offline"))
      }
      val viewModel = PersonViewModel("person-1", repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()

      assertEquals(
         _strings.getString(R.string.error_person_load),
         ((viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure as PersonLoadFailure.Failed).message,
      )
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Loading)

      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
      viewModel.onIntent(PersonIntent.Save)
      advanceUntilIdle()
      assertTrue(repository.updated.isEmpty())
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
   }

   @Test
   fun retry_clearsFailureAndPreventsParallelLoads() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
      var findCalls = 0
      val repository = object : IPersonRepository by FakePersonRepository() {
         override suspend fun findById(id: String): Result<Person?> {
            findCalls++
            return if (findCalls == 1) Result.failure(IllegalStateException("offline"))
            else Result.success(person)
         }
      }
      val viewModel = PersonViewModel("person-1", repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
      advanceUntilIdle()
      assertTrue((viewModel.stateFlow.value.mode as EditorMode.LoadFailed).failure is PersonLoadFailure.Failed)

      viewModel.onIntent(PersonIntent.RetryLoad)
      assertTrue(viewModel.stateFlow.value.mode == EditorMode.Loading)
      viewModel.onIntent(PersonIntent.RetryLoad)
      advanceUntilIdle()

      assertEquals(2, findCalls)
      assertEquals(person.toPersonForm(), viewModel.stateFlow.value.form)
      assertEquals(EditorMode.Ready, viewModel.stateFlow.value.mode)
   }

   @Test
   fun saveDuringLoad_doesNotWrite() = runTest(mainDispatcherRule.testDispatcher) {
      val repository = FakePersonRepository().apply {
         findResult = Result.success(Person(firstName = "Ada", lastName = "Lovelace", id = "person-1"))
      }
      val viewModel = PersonViewModel("person-1", repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
      viewModel.onIntent(PersonIntent.Save)
      advanceUntilIdle()

      assertTrue(repository.updated.isEmpty())
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
   }
}
