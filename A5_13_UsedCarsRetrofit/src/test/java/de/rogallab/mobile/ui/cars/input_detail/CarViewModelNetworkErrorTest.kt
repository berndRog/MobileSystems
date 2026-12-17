package de.rogallab.mobile.ui.cars.input_detail

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeCarRepository
import de.rogallab.mobile.testing.EmptyPersonReadModel
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import de.rogallab.mobile.shared.data.local.io.ImageFileStorage
import de.rogallab.mobile.shared.ui.images.ImageEdit
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarViewModelNetworkErrorTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()
   private val store = ViewModelStore()
   private val context = ApplicationProvider.getApplicationContext<Context>()
   private val strings = StringProvider(context)
   private val timing = AppTiming(delayRead = 0, delayWrite = 0)
   private val entity = Car(id = "c1", manufacturer = "VW", model = "Golf", price = 12000,
      personId = "p1", imagePaths = listOf("https://example.test/car.jpg"))

   @After fun tearDown() { store.clear() }

   private fun failures(fallback: Int): List<Pair<Throwable, Int>> = listOf(
      NetworkTimeoutException("technical socket detail") to SharedR.string.error_network_timeout,
      HttpRequestException(409, "technical conflict detail") to SharedR.string.error_http_conflict,
      SerializationException("technical JSON detail") to fallback,
      IllegalStateException("technical domain detail") to fallback,
   )

   private fun repository(
      readFailure: Throwable? = null,
      writeFailure: Throwable? = null,
      writes: MutableList<String> = mutableListOf(),
   ): ICarRepository = object : ICarRepository by FakeCarRepository() {
      override suspend fun findById(id: String): Result<Car?> =
         if (readFailure == null) Result.success(entity) else Result.failure(readFailure)
      override suspend fun create(car: Car): Result<Unit> {
         writes += "create"
         return writeFailure?.let { Result.failure(it) } ?: Result.success(Unit)
      }
      override suspend fun update(car: Car): Result<Unit> {
         writes += "update"
         return writeFailure?.let { Result.failure(it) } ?: Result.success(Unit)
      }
   }

   @get:Rule val temporaryFolder = TemporaryFolder()

   private fun create(repository: ICarRepository, id: String?): CarViewModel {
      val storage = ImageFileStorage(context, "car-network-test")
      val edit = ImageEdit(storage)
      return CarViewModel(id, repository, EmptyPersonReadModel, strings,
         CarValidator(context),
         de.rogallab.mobile.shared.ui.images.ImageEditDelegate(edit, storage,
            de.rogallab.mobile.shared.domain.images.ImageSelectionMode.APPEND, MAX_CAR_IMAGE_COUNT),
         de.rogallab.mobile.domain.usecases.CarUcCreate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository()),
         de.rogallab.mobile.domain.usecases.CarUcUpdate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository()), EffectDelegate(), timing)
         .also { store.put("car", it) }
   }

   @Test fun loadFailure_isPersistentLocalizedAndHasNoErrorEffect() =
      runTest(dispatcherRule.testDispatcher) {
         for ((failure, resource) in failures(R.string.error_car_load)) {
            val vm = create(repository(readFailure = failure), entity.id)
            vm.effects.test {
               advanceUntilIdle()
               val failureState = vm.stateFlow.value.loadFailure as CarLoadFailure.Failed
               assertEquals(strings.getString(resource), failureState.message)
               assertFalse(failureState.message.contains(requireNotNull(failure.message)))
               assertFalse(vm.stateFlow.value.isLoading)
               // A single failed request must not produce another error or navigation.
               expectNoEvents()
            }
            store.clear()
         }
      }

   @Test fun failedCreate_emitsOneErrorWithoutSuccessNavigation() =
      runTest(dispatcherRule.testDispatcher) { assertSaveFailures(isNew = true) }

   @Test fun failedUpdate_emitsOneErrorWithoutSuccessNavigation() =
      runTest(dispatcherRule.testDispatcher) { assertSaveFailures(isNew = false) }

   private suspend fun TestScope.assertSaveFailures(isNew: Boolean) {
      for ((failure, resource) in failures(R.string.error_car_save)) {
         val writes = mutableListOf<String>()
         val vm = create(repository(writeFailure = failure, writes = writes),
            if (isNew) null else entity.id)
         advanceUntilIdle()
         if (isNew) {
            vm.onIntent(CarIntent.ManufacturerChanged("VW"))
            vm.onIntent(CarIntent.ModelChanged("Golf"))
            vm.onIntent(CarIntent.SellerChanged("p1"))
            // Supply an existing transport file through the normal image intent.
            vm.onIntent(CarIntent.CameraImageTaken(temporaryFolder.newFile().absolutePath))
            advanceUntilIdle()
         }
         vm.effects.test {
            vm.onIntent(CarIntent.Save)
            advanceUntilIdle()
            val effect = awaitItem() as CarEffect.ShowError
            assertEquals(strings.getString(resource), effect.message)
            assertFalse(effect.message.contains(requireNotNull(failure.message)))
            // This also rejects success messages, successful navigation, and duplicate errors.
            expectNoEvents()
         }
         assertEquals(listOf(if (isNew) "create" else "update"), writes)
         store.clear()
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Ein einzelner Request-Fehler wird isoliert geprüft; abhängige Datenquellen
 *   liefern erfolgreiche Ergebnisse und erzeugen keine zusätzlichen Fehler.
 * - Netzwerktyp und repräsentativer HTTP-Status verwenden Shared-Ressourcen.
 *   Serialisierungs- und andere Fehler behalten den fachlichen Fallback.
 * - Fehlgeschlagenes Create und Update dürfen weder Erfolg noch Navigation melden.
 * - Die vollständige Klassifikation der Netzwerktypen wird nur in Shared getestet.
 */
