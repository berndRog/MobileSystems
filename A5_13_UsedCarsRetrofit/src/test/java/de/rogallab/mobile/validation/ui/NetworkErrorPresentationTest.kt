package de.rogallab.mobile.validation.ui

import de.rogallab.mobile.ui.*
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.testing.readSelection
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.*
import de.rogallab.mobile.ui.people.create_update.*
import de.rogallab.mobile.ui.people.list.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.ui.people.create_update.PersonEditorMode
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "de")
class NetworkErrorPresentationTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()
   private val _store = ViewModelStore()
   private val _context = ApplicationProvider.getApplicationContext<Context>()
   private val _strings = StringProvider(_context)
   private val _person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")

   @Before fun setUp() { Alog.set(useAndroidLog = true) }
   @After fun tearDown() { _store.clear(); ShadowLog.clear() }

   private fun failures(fallback: Int): List<Pair<Throwable, Int?>> = listOf(
      NetworkTimeoutException("technical socket detail") to SharedR.string.error_network_timeout,
      HttpRequestException(401, "technical credentials") to SharedR.string.error_http_unauthorized,
      HttpRequestException(409, "technical conflict") to SharedR.string.error_http_conflict,
      HttpRequestException(503, "technical server") to SharedR.string.error_http_server,
      HttpRequestException(418, "technical HTTP") to SharedR.string.error_http_request,
      SerializationException("technical JSON") to fallback,
      IllegalStateException("technical domain") to fallback,
      CancellationException("cancelled") to null,
   )

   private fun expected(failure: Throwable, resource: Int): String =
      if (resource == SharedR.string.error_http_request)
         _strings.getString(resource, (failure as HttpRequestException).code)
      else _strings.getString(resource)

   private fun assertLog(tag: String, failure: Throwable, resource: Int?) {
      val logs = ShadowLog.getLogsForTag(tag).filter { it.type == Log.ERROR }
      assertEquals(if (resource == null) 0 else 1, logs.size)
      if (resource != null) {
         assertSame(failure, logs.single().throwable)
      }
   }

   private fun createPerson(
      repository: FakePersonRepository,
      id: String?,
      storage: FakeImageFileStorage = FakeImageFileStorage(),
   ): PersonViewModel {
      return PersonViewModel(
         personId = id,
         _repository = repository,
         _carReadModel = FakeCarReadModel(),
         _storage = storage,
         _strings = _strings,
         _validator = PersonValidator(_context),
         effectDelegate = EffectDelegate(),
         _personUcSave = PersonUcSave(repository, FakeImageRepository(), storage),
      ).also { _store.put("person", it) }
   }

   private fun createPeople(
      repository: FakePersonRepository,
      results: Flow<Result<List<Person>>>,
   ): PeopleViewModel {
      val readModel = object : IPersonReadModel by EmptyPersonReadModel {
         override suspend fun selectListItems() = results.readSelection().map { people ->
            people.map { PersonListItem(it.id, it.fullName, it.email, it.phone, it.imagePath) }
         }
      }
      return PeopleViewModel(readModel, repository, _strings, EffectDelegate()).also {
         _store.put("people", it)
         it.onIntent(PeopleIntent.Read)
      }
   }

   @Test fun editorLoad_localizesPersistentFailure_withoutAnEffect_andRetryClearsIt() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_load)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { findResult = Result.failure(failure) }
            val vm = createPerson(repository, "p1")
            vm.effects.test {
               advanceUntilIdle()
               if (resource == null) assertEquals(PersonEditorMode.Loading, vm.stateFlow.value.mode)
               else {
                  assertEquals(
                     PersonEditorMode.LoadFailed(PersonLoadFailure.Failed(expected(failure, resource))),
                     vm.stateFlow.value.mode,
                  )
                  repository.findResult = Result.success(_person)
                  vm.onIntent(PersonIntent.RetryLoad)
                  advanceUntilIdle()
                  assertEquals(PersonEditorMode.Ready, vm.stateFlow.value.mode)
               }
               expectNoEvents()
            }
            assertLog("<-PersonViewModel", failure, resource)
            _store.clear()
         }
      }

   @Test fun listLoad_localizesPersistentFailure_withoutAnEffect_andRetryClearsIt() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_people_observe)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { findResult = Result.success(_person) }
            val results = MutableStateFlow<Result<List<Person>>>(Result.failure(failure))
            val vm = createPeople(repository, results)
            vm.effects.test {
               advanceUntilIdle()
               if (resource == null) assertNull(vm.stateFlow.value.loadFailure)
               else {
                  assertEquals(expected(failure, resource), vm.stateFlow.value.loadFailure)
                  assertFalse(vm.stateFlow.value.isLoading)
                  results.value = Result.success(listOf(_person))
                  vm.onIntent(PeopleIntent.RetryLoad)
                  advanceUntilIdle()
                  assertNull(vm.stateFlow.value.loadFailure)
               }
               expectNoEvents()
            }
            assertLog("<-PeopleViewModel", failure, resource)
            _store.clear()
         }
      }

   @Test fun save_localizesExactlyOneEffect_andPreservesCauseWithoutCommittingImages() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_save)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply { createResult = Result.failure(failure) }
            val storage = FakeImageFileStorage()
            val vm = createPerson(repository, null, storage)
            vm.onIntent(PersonIntent.CameraImageTaken("/images/ada.jpg"))
            vm.onIntent(PersonIntent.FirstNameChange("Ada"))
            vm.onIntent(PersonIntent.LastNameChange("Lovelace"))
            vm.effects.test {
               vm.onIntent(PersonIntent.Save)
               advanceUntilIdle()
               if (resource != null) assertEquals(
                  PersonEffect.ShowError(expected(failure, resource)), awaitItem())
               expectNoEvents()
            }
            assertTrue(storage.deletedPaths.isEmpty())
            assertLog("<-PersonViewModel", failure, resource)
            _store.clear()
         }
      }

   @Test fun delete_localizesExactlyOneEffect_andKeepsTheFeatureFallback() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_person_remove)) {
            ShadowLog.clear()
            val repository = FakePersonRepository().apply {
               findResult = Result.success(_person)
               removeResult = Result.failure(failure)
            }
            val vm = createPeople(repository, flowOf(Result.success(listOf(_person))))
            advanceUntilIdle()
            vm.effects.test {
               vm.onIntent(PeopleIntent.ConfirmRemove(_person.id))
               advanceUntilIdle()
               if (resource != null) {
                  val expectedResource = if (resource == SharedR.string.error_http_conflict)
                     R.string.error_person_has_relations else resource
                  assertEquals(PeopleEffect.ShowError(expected(failure, expectedResource)), awaitItem())
               }
               expectNoEvents()
            }
            assertTrue(repository.removed.isEmpty())
            assertLog("<-PeopleViewModel", failure, resource)
            _store.clear()
         }
      }

   @Test fun thrownListFailure_usesTheSamePersistentMessageWithoutAnEffect() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_people_observe)) {
            ShadowLog.clear()
            val results = kotlinx.coroutines.flow.flow<Result<List<Person>>> { throw failure }
            val vm = createPeople(FakePersonRepository(), results)
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(resource?.let { expected(failure, it) }, vm.stateFlow.value.loadFailure)
               expectNoEvents()
            }
            assertLog("<-PeopleViewModel", failure, resource)
            _store.clear()
         }
      }

   @Test fun missingPerson_remainsTheFeatureSpecificNotFoundState() =
      runTest(dispatcherRule.testDispatcher) {
         ShadowLog.clear()
         val vm = createPerson(FakePersonRepository(), "missing")
         vm.effects.test {
            advanceUntilIdle()
            val mode = vm.stateFlow.value.mode as PersonEditorMode.LoadFailed
            val failure = mode.failure as PersonLoadFailure.NotFound
            assertEquals(_strings.getString(R.string.error_person_not_found), failure.message)
            expectNoEvents()
         }
         assertTrue(ShadowLog.getLogsForTag("<-PersonViewModel").none { it.type == Log.ERROR })
      }
}

/*
 * Test notes
 * - Both ViewModels are checked with the same failures: network type, HTTP
 *   status, serialization and cancellation.
 * - A persistent failure stays in the state. A one-time failure emits
 *   exactly one effect. Logging receives the original cause exactly once.
 * - Retry and NotFound keep their meaning.
 */
