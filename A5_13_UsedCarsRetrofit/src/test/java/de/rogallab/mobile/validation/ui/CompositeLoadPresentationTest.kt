package de.rogallab.mobile.validation.ui

import de.rogallab.mobile.ui.*
import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.data.readmodels.*
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.data.remote.dtos.*
import de.rogallab.mobile.data.repositories.*
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.*
import de.rogallab.mobile.ui.cars.list.*
import de.rogallab.mobile.ui.tdrives.list.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CompositeLoadPresentationTest {
   @get:Rule val dispatcher = MainDispatcherRule()
   private val _failure = NetworkTimeoutException("technical details from dependent requests")
   private val _strings = FakeStringProvider()
   private val _cars = CarRepository(object : ICarWebservice by FakeCarWebservice() {
      override suspend fun getAll(): List<CarDto> = throw _failure
   }, NetworkExceptionMapper())
   private val _driveWebservice = object : ITDriveWebservice by FakeTDriveWebservice() {
      override suspend fun getListItems(): List<TDriveListItemDto> = throw _failure
   }
   private val _drives = TDriveRepository(
      _driveWebservice, NetworkExceptionMapper(), kotlinx.serialization.json.Json { ignoreUnknownKeys = true },
   )

   @Test fun carList_requestFailure_producesOnePersistentErrorAndOneLog() =
      runTest(dispatcher.testDispatcher) {
         Alog.set(useAndroidLog = true)
         ShadowLog.clear()
         val web = object : ICarWebservice by FakeCarWebservice() {
            override suspend fun getListItems(): List<CarListItemDto> = throw _failure
         }
         val vm = CarsViewModel(CarReadModel(web, NetworkExceptionMapper()),
            _cars, _strings, EffectDelegate()).also { it.onIntent(CarsIntent.Read) }
         val store = ViewModelStore().also { it.put("cars", vm) }
         try {
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(_strings.getString(SharedR.string.error_network_timeout), vm.stateFlow.value.loadFailure)
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
            }
            assertOneLog("<-CarsViewModel")
         } finally { store.clear(); Alog.reset() }
      }

   @Test fun testDriveList_requestFailure_producesOnePersistentErrorAndOneLog() =
      runTest(dispatcher.testDispatcher) {
         Alog.set(useAndroidLog = true)
         ShadowLog.clear()
         val vm = TDrivesViewModel(TDriveReadModel(_driveWebservice, NetworkExceptionMapper()),
            _drives, _strings, EffectDelegate()).also { it.onIntent(TDrivesIntent.Read) }
         val store = ViewModelStore().also { it.put("drives", vm) }
         try {
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(_strings.getString(SharedR.string.error_network_timeout), vm.stateFlow.value.loadFailure)
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
            }
            assertOneLog("<-TDrivesViewModel")
         } finally { store.clear(); Alog.reset() }
      }

   private fun assertOneLog(tag: String) {
      val errors = ShadowLog.getLogsForTag(tag).filter { it.type == Log.ERROR }
      assertEquals(1, errors.size)
      assertSame(_failure, errors.single().throwable)
   }
}
