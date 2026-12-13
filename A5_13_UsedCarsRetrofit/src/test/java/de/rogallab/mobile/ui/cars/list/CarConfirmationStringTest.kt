package de.rogallab.mobile.ui.cars.list

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.CarListItem
import kotlinx.coroutines.flow.flowOf
import de.rogallab.mobile.domain.usecases.CarUcDelete
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeImageFileStorage
import de.rogallab.mobile.testing.FakeCarRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarConfirmationStringTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test fun confirmation_formatsOneFullName_inEnglishAndGerman() =
      runTest(dispatcherRule.testDispatcher) {
         val application = ApplicationProvider.getApplicationContext<Context>()
         val car = de.rogallab.mobile.domain.entities.Car(id = "c1", manufacturer = "Ford", model = "Focus")
         for ((language, expected) in listOf(
            "en" to "Really delete Ford Focus?",
            "de-DE" to "Ford Focus wirklich löschen?",
         )) {
            val configuration = Configuration(application.resources.configuration).apply {
               setLocale(Locale.forLanguageTag(language))
            }
            // Android-Resources und den echten Provider statt eines Formatierungs-Fakes verwenden.
            val context = application.createConfigurationContext(configuration)
            val repository = FakeCarRepository()
            val viewModel = CarsViewModel(
               _readModel = object : ICarReadModel {
                  override fun observeListItems() = flowOf(Result.success(listOf(
                     CarListItem(car.id, car.displayName, null, null, null)
                  )))
                  override fun observeSelectItems() = flowOf(Result.success(
                     emptyList<de.rogallab.mobile.domain.readmodels.CarSelectItem>()))
                  override suspend fun findBySellerId(sellerId: String) =
                     Result.success(emptyList<de.rogallab.mobile.domain.readmodels.SellerCarItem>())
               },
               _carUcDelete = CarUcDelete(repository, FakeImageFileStorage()),
               _stringProvider = StringProvider(context),
               _effectDelegate = EffectDelegate(),
               _timing = AppTiming(delayRead = 0, delayWrite = 0),
            )
            val store = ViewModelStore().also { it.put("people", viewModel) }
            try {
               advanceUntilIdle()
               viewModel.effects.test {
                  viewModel.onIntent(CarsIntent.RequestRemove(car.id))
                  advanceUntilIdle()
                  val confirmation = awaitItem() as CarsEffect.ConfirmRemove
                  assertEquals(expected, confirmation.message)
                  assertEquals(car.id, confirmation.carId)
                  expectNoEvents()
               }
            } finally {
               store.clear()
            }
         }
      }
}
