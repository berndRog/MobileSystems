package de.rogallab.mobile.validation.ui.people

import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.testing.EditorFixture
import de.rogallab.mobile.testing.FakeCarReadModel
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class PersonSellerCarsTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = EditorFixture()

   @After fun close() = _fixture.close()

   @Test fun sellerCarsLoadOnDemandAndRetryPreservesTheEditedForm() = runTest(main.testDispatcher) {
      val calls = mutableListOf<String>()
      val retry = CompletableDeferred<Result<List<SellerCarItem>>>()
      val carReadModel = object : ICarReadModel by FakeCarReadModel() {
         override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> {
            calls += sellerId
            return if (calls.size == 1) Result.failure(IllegalStateException("offline")) else retry.await()
         }
      }
      _fixture.repository.findResult = Result.success(Person(id = "p1", firstName = "Ada", lastName = "Lovelace"))
      val editor = _fixture.open(id = "p1", carReadModel = carReadModel)
      runCurrent()
      editor.onIntent(PersonIntent.FirstNameChange("Edited"))
      val form = editor.stateFlow.value.form
      assertTrue(calls.isEmpty())

      editor.effects.test {
         editor.onIntent(PersonIntent.CarsRequested)
         runCurrent()
         assertTrue(awaitItem() is PersonEffect.ShowError)
         assertFalse(editor.stateFlow.value.isCarsLoading)

         repeat(2) { editor.onIntent(PersonIntent.CarsRequested) }
         runCurrent()
         assertEquals(listOf("p1", "p1"), calls)
         assertTrue(editor.stateFlow.value.isCarsLoading)

         val cars = listOf(SellerCarItem("c1", "Fiat 500", null, 15000))
         retry.complete(Result.success(cars))
         runCurrent()
         assertEquals(PersonEffect.ShowCars, awaitItem())
         assertEquals(cars, editor.stateFlow.value.cars)
         assertEquals(form, editor.stateFlow.value.form)
         expectNoEvents()
      }
   }
}
