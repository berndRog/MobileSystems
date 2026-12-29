package de.rogallab.mobile.validation.ui.cars.list

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeCarReadModel
import de.rogallab.mobile.testing.FakeCarRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarsViewModelTest {
   @get:Rule val main = MainDispatcherRule()
   private val _store = ViewModelStore()
   private val _strings = FakeStringProvider()
   private val _repository = FakeCarRepository()
   private val _golf = CarListItem("c1", "VW Golf", null, 12000, "Ada Lovelace")

   @After fun close() = _store.clear()

   private fun open(readModel: ICarReadModel = FakeCarReadModel(listOf(_golf))) = CarsViewModel(
      _readModel = readModel,
      _repository = _repository,
      _strings = _strings,
      effectDelegate = EffectDelegate(),
      _timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { _store.put("cars", it) }

   @Test fun failedObservationOffersRetry() = runTest(main.testDispatcher) {
      val cars = FakeCarReadModel(listOf(_golf))
      var observations = 0
      val readModel = object : ICarReadModel by cars {
         override fun observeListItems(): Flow<Result<List<CarListItem>>> = flow {
            if (++observations == 1) emit(Result.failure(IllegalStateException("offline")))
            else emitAll(cars.itemsFlow)
         }
      }
      val list = open(readModel)
      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)

      list.onIntent(CarsIntent.RetryLoad)
      runCurrent()
      assertNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(_golf), list.stateFlow.value.listItems)
      assertEquals(2, observations)
   }

   @Test fun requestAsksFirstAndDeletesNothing() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(CarsIntent.RequestRemove(_golf.id))
         val effect = awaitItem() as CarsEffect.ConfirmRemove
         assertEquals(_golf.id, effect.carId)
         assertEquals(
            _strings.getString(R.string.message_car_remove_confirm, _golf.displayName),
            effect.message,
         )
         assertTrue(_repository.removed.isEmpty())
      }
   }

   @Test fun confirmedRemoveDeletesAndShowsASuccessMessage() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(CarsIntent.ConfirmRemove(_golf.id))
         val message = awaitItem() as CarsEffect.ShowMessage
         assertEquals(_strings.getString(R.string.message_car_removed, _golf.displayName), message.message)
         assertEquals(listOf(_golf.id), _repository.removed)
      }
   }

   @Test fun rejectedRemoveNamesTheTestDrives() = runTest(main.testDispatcher) {
      _repository.removeResult = Result.failure(IllegalStateException("FOREIGN KEY constraint failed"))
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(CarsIntent.ConfirmRemove(_golf.id))
         val error = awaitItem() as CarsEffect.ShowError
         assertEquals(_strings.getString(R.string.error_car_remove), error.message)
         assertTrue(_repository.removed.isEmpty())
         assertEquals(listOf(_golf), list.stateFlow.value.listItems)
      }
   }
}
