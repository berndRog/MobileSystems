package de.rogallab.mobile.validation.ui.people

import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.testing.PersonEditorFixture
import de.rogallab.mobile.ui.people.create_detail.PersonEditorMode
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The person editor loads the offered cars only on request.
 * These tests check loading, the retry by a second request and the guards.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonCarsTest {
   @get:Rule val main = MainDispatcherRule()
   private val fixture = PersonEditorFixture()
   private val ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
   private val golf = SellerCarItem(id = "c1", displayName = "VW Golf",
      primaryImagePath = null, price = 12000)

   @After fun close() = fixture.close()

   @Test fun requestedCarsAreShownAndKeepTheEditedForm() = runTest(main.testDispatcher) {
      fixture.repository.findResult = Result.success(ada)
      fixture.carReadModel.sellerCars = { Result.success(listOf(golf)) }
      val editor = fixture.open(id = ada.id)
      runCurrent()
      // Given: unsaved input in the form.
      editor.onIntent(PersonIntent.FirstNameChange("Anna Lena"))
      val form = editor.stateFlow.value.form
      assertTrue(fixture.carReadModel.sellerRequests.isEmpty())

      editor.effects.test {
         // When
         editor.onIntent(PersonIntent.CarsRequested)
         assertTrue(editor.stateFlow.value.isCarsLoading)
         // Then
         assertEquals(PersonEffect.ShowCars, awaitItem())
         assertEquals(listOf(golf), editor.stateFlow.value.cars)
         assertFalse(editor.stateFlow.value.isCarsLoading)
         assertEquals(listOf(ada.id), fixture.carReadModel.sellerRequests)
         assertEquals(form, editor.stateFlow.value.form)
      }
   }

   @Test fun failedLoadShowsAnErrorAndASecondRequestRetries() = runTest(main.testDispatcher) {
      fixture.repository.findResult = Result.success(ada)
      fixture.carReadModel.sellerCars = { Result.failure(IllegalStateException("offline")) }
      val editor = fixture.open(id = ada.id)
      runCurrent()

      editor.effects.test {
         editor.onIntent(PersonIntent.CarsRequested)
         val error = awaitItem() as PersonEffect.ShowError
         assertEquals(fixture.strings.getString(R.string.error_cars_load), error.message)
         assertFalse(editor.stateFlow.value.isCarsLoading)
         assertEquals(PersonEditorMode.Ready, editor.stateFlow.value.mode)

         fixture.carReadModel.sellerCars = { Result.success(listOf(golf)) }
         editor.onIntent(PersonIntent.CarsRequested)
         assertEquals(PersonEffect.ShowCars, awaitItem())
         assertEquals(2, fixture.carReadModel.sellerRequests.size)
      }
   }

   @Test fun carsArrivingDuringSaveDoNotOpenTheSheetAfterAFailedSave() =
      runTest(main.testDispatcher) {
         fixture.repository.findResult = Result.success(ada)
         val cars = CompletableDeferred<Result<List<SellerCarItem>>>()
         fixture.carReadModel.sellerCars = { cars.await() }
         val write = CompletableDeferred<Result<Unit>>()
         val repository = object : IPersonRepository by fixture.repository {
            override suspend fun update(person: Person): Result<Unit> = write.await()
         }
         val editor = fixture.open(id = ada.id, repository = repository)
         runCurrent()

         editor.effects.test {
            // Given: the cars are still loading when Save starts.
            editor.onIntent(PersonIntent.CarsRequested)
            runCurrent()
            editor.onIntent(PersonIntent.Save)
            assertEquals(PersonEditorMode.Saving, editor.stateFlow.value.mode)

            // When: the cars arrive during Save, then Save fails.
            cars.complete(Result.success(listOf(golf)))
            runCurrent()
            expectNoEvents()
            write.complete(Result.failure(IllegalStateException("write failed")))

            // Then: only the save error appears, no late ShowCars.
            assertTrue(awaitItem() is PersonEffect.ShowError)
            assertEquals(PersonEditorMode.Ready, editor.stateFlow.value.mode)
            assertEquals(listOf(golf), editor.stateFlow.value.cars)
            expectNoEvents()
         }
      }

   @Test fun requestIsIgnoredForANewPersonAndWhileLoading()= runTest(main.testDispatcher) {
      val newEditor = fixture.open()
      newEditor.onIntent(PersonIntent.CarsRequested)
      runCurrent()
      assertTrue(fixture.carReadModel.sellerRequests.isEmpty())

      fixture.repository.findResult = Result.success(ada)
      val gate = CompletableDeferred<Result<List<SellerCarItem>>>()
      fixture.carReadModel.sellerCars = { gate.await() }
      val editor = fixture.open(id = ada.id)
      runCurrent()
      repeat(3) { editor.onIntent(PersonIntent.CarsRequested) }
      runCurrent()
      assertEquals(1, fixture.carReadModel.sellerRequests.size)

      gate.complete(Result.success(emptyList()))
      runCurrent()
      assertFalse(editor.stateFlow.value.isCarsLoading)
   }
}
