package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import androidx.lifecycle.ViewModelStore
import de.rogallab.mobile.domain.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonViewModelNameInputTest {
   private val dispatcher = StandardTestDispatcher()

   @Before fun setUp() {
      Alog.set(useAndroidLog = false)
      Dispatchers.setMain(dispatcher)
   }

   @After fun tearDown() {
      Dispatchers.resetMain()
      Alog.reset()
   }

   @Test fun nameChanges_preserveRawWhitespace() {
      val viewModel = PersonViewModel(null, RecordingRepository())
      for (input in listOf(" Anna", "Anna ", "Anna Lena", "  Anna  Lena  ")) {
         viewModel.onIntent(PersonIntent.FirstNameChange(input))
         viewModel.onIntent(PersonIntent.LastNameChange(input))
         assertEquals(input, viewModel.stateFlow.value.person.firstName)
         assertEquals(input, viewModel.stateFlow.value.person.lastName)
      }
   }

   @Test fun nameChanges_acceptEveryPrefixOfDoubleNames() {
      val viewModel = PersonViewModel(null, RecordingRepository())
      // Enthält "Anna " und "Meyer ", bevor der nächste Buchstabe eingegeben wird.
      for (name in listOf("Anna Lena", "Meyer Schmidt")) {
         for (length in 0..name.length) {
            val input = name.take(length)
            viewModel.onIntent(PersonIntent.FirstNameChange(input))
            viewModel.onIntent(PersonIntent.LastNameChange(input))
            assertEquals(input, viewModel.stateFlow.value.person.firstName)
            assertEquals(input, viewModel.stateFlow.value.person.lastName)
         }
      }
   }

   @Test fun save_createAndUpdatePersistTheNormalizedUiSnapshot() = runTest(dispatcher) {
      for (isNew in listOf(true, false)) {
         val repository = RecordingRepository()
         val viewModel = PersonViewModel(if (isNew) null else "p1", repository)
         val store = ViewModelStore().also { it.put("person", viewModel) }
         try {
            advanceUntilIdle()
            viewModel.onIntent(PersonIntent.FirstNameChange("  Anna  Lena  "))
            viewModel.onIntent(PersonIntent.LastNameChange("  Meyer  Schmidt  "))
            assertEquals("  Anna  Lena  ", viewModel.stateFlow.value.person.firstName)
            assertEquals("  Meyer  Schmidt  ", viewModel.stateFlow.value.person.lastName)

            viewModel.onIntent(PersonIntent.Save)

            val normalized = viewModel.stateFlow.value.person
            assertEquals("Anna  Lena", normalized.firstName)
            assertEquals("Meyer  Schmidt", normalized.lastName)
            assertTrue(repository.created.isEmpty())
            assertTrue(repository.updated.isEmpty())
            advanceUntilIdle()
            assertEquals(normalized,
               (if (isNew) repository.created else repository.updated).single())
            assertTrue((if (isNew) repository.updated else repository.created).isEmpty())
            assertEquals(normalized, viewModel.stateFlow.value.person)
         } finally {
            store.clear()
         }
      }
   }

   private class RecordingRepository : IPersonRepository {
      val created = mutableListOf<Person>()
      val updated = mutableListOf<Person>()
      override fun observeAll() = flowOf(Result.success(emptyList<Person>()))
      override suspend fun findById(id: String): Result<Person?> =
         Result.success(Person(id = id, firstName = "Ada", lastName = "Lovelace"))
      override suspend fun create(person: Person): Result<Unit> {
         created += person
         return Result.success(Unit)
      }
      override suspend fun update(person: Person): Result<Unit> {
         updated += person
         return Result.success(Unit)
      }
      override suspend fun remove(person: Person): Result<Unit> = Result.success(Unit)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Eingabe-Intents speichern Rohwerte einschließlich äußerer und innerer
 *   Leerzeichen. Jeder Präfix des Doppelnamens wird separat geprüft.
 * - Save normalisiert die Namen im UI-State vor dem Repository-Aufruf.
 *   Create und Update müssen genau denselben normalisierten Snapshot erhalten.
 * - Der Testdispatcher macht die Reihenfolge ohne reale Wartezeiten prüfbar.
 *   Das einfache Repository-Interface benötigt keine weiteren Produktionsbausteine.
 */
