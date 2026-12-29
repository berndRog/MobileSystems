package de.rogallab.mobile.validation.ui.people.create_update

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonForm
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonUiState
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.toPersonForm
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonCancelValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _strings = StringProvider(_context)
   private val _validator = PersonValidator(_context)
   private val _original = Person(
      id = "person-1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = "ada@example.org",
      phone = "0511 123",
      imagePath = "ada.jpg",
   )

   @Test
   fun cancelCreateClearsTheFormAndUsesANewIdWithoutWriting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository()
         val vm = PersonViewModel(null, repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
         val firstId = vm.stateFlow.value.form.id
         vm.onIntent(PersonIntent.FirstNameChange("Ada"))
         vm.onIntent(PersonIntent.LastNameChange("Lovelace"))
         vm.onIntent(PersonIntent.EmailChange("unfinished"))
         vm.onIntent(PersonIntent.PhoneChange("0511 123"))

         vm.effects.test {
            vm.onIntent(PersonIntent.Cancel)
            advanceUntilIdle()

            val current = vm.stateFlow.value
            assertNotEquals(firstId, current.form.id)
            assertEquals(PersonUiState(form = PersonForm(id = current.form.id)), current)
            assertTrue(repository.created.isEmpty())
            assertTrue(repository.updated.isEmpty())
            assertTrue(repository.removed.isEmpty())
            expectNoEvents()
         }
      }

   @Test
   fun cancelUpdateReloadsStoredValuesWithoutWriting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val source = FakePersonRepository().apply { findResult = Result.success(_original) }
         var reads = 0
         val repository = object : IPersonRepository by source {
            override suspend fun findById(id: String): Result<Person?> {
               reads++
               assertEquals(_original.id, id)
               return source.findById(id)
            }
         }
         val vm = PersonViewModel(_original.id, repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
         advanceUntilIdle()
         vm.onIntent(PersonIntent.FirstNameChange("Changed"))
         vm.onIntent(PersonIntent.EmailChange("unfinished"))
         vm.onIntent(PersonIntent.PhoneChange("changed"))

         vm.effects.test {
            vm.onIntent(PersonIntent.Cancel)
            assertEquals(EditorMode.Loading, vm.stateFlow.value.mode)
            advanceUntilIdle()

            assertEquals(2, reads)
            assertEquals(_original.toPersonForm(), vm.stateFlow.value.form)
            assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
            assertTrue(!vm.stateFlow.value.isNew)
            assertTrue(source.created.isEmpty())
            assertTrue(source.updated.isEmpty())
            assertTrue(source.removed.isEmpty())
            expectNoEvents()
         }
      }

   @Test
   fun cancelDuringLoadingDoesNotStartAnotherOperation() =
      runTest(mainDispatcherRule.testDispatcher) {
         val source = FakePersonRepository()
         val gate = CompletableDeferred<Result<Person?>>()
         var reads = 0
         val repository = object : IPersonRepository by source {
            override suspend fun findById(id: String): Result<Person?> {
               reads++
               return gate.await()
            }
         }
         val vm = PersonViewModel(_original.id, repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
         advanceUntilIdle()
         val loading = vm.stateFlow.value
         assertEquals(EditorMode.Loading, loading.mode)
         assertEquals(1, reads)

         vm.effects.test {
            vm.onIntent(PersonIntent.Cancel)
            advanceUntilIdle()

            assertEquals(loading, vm.stateFlow.value)
            assertEquals(1, reads)
            assertTrue(source.created.isEmpty())
            assertTrue(source.updated.isEmpty())
            assertTrue(source.removed.isEmpty())
            expectNoEvents()

            gate.complete(Result.success(_original))
            advanceUntilIdle()
            assertEquals(1, reads)
            assertEquals(_original.toPersonForm(), vm.stateFlow.value.form)
            assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
            expectNoEvents()
         }
      }

   @Test
   fun cancelAfterLoadFailureReloadsTheStoredPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakePersonRepository().apply {
            findResult = Result.failure(IllegalStateException("load failed"))
         }
         val vm = PersonViewModel(_original.id, repository, _strings, _validator, EffectDelegate(), AppTiming(0, 0))
         advanceUntilIdle()
         assertTrue(vm.stateFlow.value.mode is EditorMode.LoadFailed)
         repository.findResult = Result.success(_original)

         vm.effects.test {
            vm.onIntent(PersonIntent.Cancel)
            assertEquals(EditorMode.Loading, vm.stateFlow.value.mode)
            advanceUntilIdle()

            assertEquals(_original.toPersonForm(), vm.stateFlow.value.form)
            assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
            assertTrue(repository.created.isEmpty())
            assertTrue(repository.updated.isEmpty())
            assertTrue(repository.removed.isEmpty())
            expectNoEvents()
         }
      }
}
