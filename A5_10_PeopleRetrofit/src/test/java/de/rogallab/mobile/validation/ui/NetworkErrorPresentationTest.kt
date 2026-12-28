package de.rogallab.mobile.validation.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.EditorFixture
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonLoadFailure
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "de")
class NetworkErrorPresentationTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()
   private val _store = ViewModelStore()
   private val _fixture = EditorFixture()
   private val _context = ApplicationProvider.getApplicationContext<Context>()
   private val _strings = StringProvider(_context)
   private val _person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")

   // The logs are read from ShadowLog. MainDispatcherRule disables them.
   @Before fun setUp() { Alog.set(useAndroidLog = true) }
   @After fun tearDown() { _store.clear(); _fixture.close(); ShadowLog.clear() }

   // Network failures get a specific text. Other failures use the fallback.
   private fun failures(fallback: Int): List<Pair<Throwable, Int>> = listOf(
      NetworkTimeoutException("technical socket detail") to SharedR.string.error_network_timeout,
      HttpRequestException(401, "technical credentials") to SharedR.string.error_http_unauthorized,
      HttpRequestException(409, "technical conflict") to SharedR.string.error_http_conflict,
      HttpRequestException(503, "technical server") to SharedR.string.error_http_server,
      HttpRequestException(418, "technical HTTP") to SharedR.string.error_http_request,
      SerializationException("technical JSON") to fallback,
      IllegalStateException("technical domain") to fallback,
   )

   private fun expected(failure: Throwable, resource: Int): String =
      if (resource == SharedR.string.error_http_request)
         _strings.getString(resource, (failure as HttpRequestException).code)
      else _strings.getString(resource)

   // Each failure is logged exactly once and keeps its cause.
   private fun assertLoggedOnce(tag: String, failure: Throwable) {
      val logs = ShadowLog.getLogsForTag(tag).filter { it.type == Log.ERROR }
      assertEquals(1, logs.size)
      assertSame(failure, logs.single().throwable)
   }

   private fun openEditor(repository: FakePersonRepository, id: String?): PersonViewModel =
      _fixture.open(id = id, repository = repository, strings = _strings)

   private fun openList(
      repository: FakePersonRepository,
      response: () -> Result<List<Person>>,
   ): PeopleViewModel {
      val readModel = object : IPersonReadModel {
         override suspend fun selectListItems() = response().map { people ->
            people.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) }
         }
      }
      return PeopleViewModel(
         _readModel = readModel,
         _repository = repository,
         _strings = _strings,
         effectDelegate = EffectDelegate(),
      ).also {
         _store.put("people", it)
         it.onIntent(PeopleIntent.Read)
      }
   }

   @Test fun editorLoad_localizesPersistentFailure_withoutAnEffect_andRetryClearsIt() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_load)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { findResult = Result.failure(failure) }
            val vm = openEditor(repository, "p1")
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(
                  EditorMode.LoadFailed(PersonLoadFailure.Failed(expected(failure, resource))),
                  vm.stateFlow.value.mode,
               )
               repository.findResult = Result.success(_person)
               vm.onIntent(PersonIntent.RetryLoad)
               advanceUntilIdle()
               assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
               expectNoEvents()
            }
            assertLoggedOnce("<-PersonViewModel", failure)
            _fixture.close()
         }
      }

   @Test fun listLoad_localizesPersistentFailure_withoutAnEffect_andRetryClearsIt() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_people_observe)) {
            ShadowLog.clear()
            var response: Result<List<Person>> = Result.failure(failure)
            val vm = openList(FakePersonRepository()) { response }
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(expected(failure, resource), vm.stateFlow.value.loadFailure)
               assertFalse(vm.stateFlow.value.isLoading)
               response = Result.success(listOf(_person))
               vm.onIntent(PeopleIntent.RetryLoad)
               advanceUntilIdle()
               assertNull(vm.stateFlow.value.loadFailure)
               expectNoEvents()
            }
            assertLoggedOnce("<-PeopleViewModel", failure)
            _store.clear()
         }
      }

   @Test fun save_localizesExactlyOneEffect_andPreservesTheCause() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_save)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { createResult = Result.failure(failure) }
            val vm = openEditor(repository, null)
            vm.onIntent(PersonIntent.FirstNameChange("Ada"))
            vm.onIntent(PersonIntent.LastNameChange("Lovelace"))
            vm.effects.test {
               vm.onIntent(PersonIntent.Save)
               advanceUntilIdle()
               assertEquals(PersonEffect.ShowError(expected(failure, resource)), awaitItem())
               expectNoEvents()
            }
            assertLoggedOnce("<-PersonViewModel", failure)
            _fixture.close()
         }
      }

   @Test fun delete_localizesExactlyOneEffect_andKeepsTheFeatureFallback() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_remove)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { removeResult = Result.failure(failure) }
            val vm = openList(repository) { Result.success(listOf(_person)) }
            advanceUntilIdle()
            vm.effects.test {
               vm.onIntent(PeopleIntent.ConfirmRemove(_person.id))
               advanceUntilIdle()
               assertEquals(PeopleEffect.ShowError(expected(failure, resource)), awaitItem())
               expectNoEvents()
            }
            assertTrue(repository.removed.isEmpty())
            assertLoggedOnce("<-PeopleViewModel", failure)
            _store.clear()
         }
      }

   @Test fun missingPerson_remainsTheFeatureSpecificNotFoundState() =
      runTest(dispatcherRule.testDispatcher) {
         ShadowLog.clear()
         val vm = openEditor(FakePersonRepository(), "missing")
         vm.effects.test {
            advanceUntilIdle()
            assertEquals(
               EditorMode.LoadFailed(
                  PersonLoadFailure.NotFound(_strings.getString(R.string.error_person_not_found)),
               ),
               vm.stateFlow.value.mode,
            )
            expectNoEvents()
         }
         assertTrue(ShadowLog.getLogsForTag("<-PersonViewModel").none { it.type == Log.ERROR })
      }
}
