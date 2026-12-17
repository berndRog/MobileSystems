package de.rogallab.mobile.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.readmodels.*
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.data.remote.dtos.*
import de.rogallab.mobile.data.repositories.*
import de.rogallab.mobile.domain.usecases.*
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
   private val failure = NetworkTimeoutException("technical details from dependent requests")
   private val strings = FakeStringProvider()
   private val timing = AppTiming(delayRead = 0, delayWrite = 0)
   private val persons = PersonRepository(object : IPersonWebservice by FakePersonWebservice() {
      override suspend fun getAll(): List<PersonDto> = throw failure
   }, NetworkExceptionMapper())
   private val cars = CarRepository(object : ICarWebservice by FakeCarWebservice() {
      override suspend fun getAll(): List<CarDto> = throw failure
   }, NetworkExceptionMapper())
   private val drives = TDriveRepository(object : ITDriveWebservice by FakeTDriveWebservice() {
      override suspend fun getAll(): List<TDriveDto> = throw failure
   }, NetworkExceptionMapper())

   @Test fun carList_combinedRequestFailures_produceOnePersistentErrorAndOneLog() =
      runTest(dispatcher.testDispatcher) {
         Alog.set(useAndroidLog = true)
         ShadowLog.clear()
         val vm = CarsViewModel(CarReadModel(cars, persons, dispatcher.testDispatcher),
            CarUcDelete(cars), strings, EffectDelegate(), timing).also { it.onIntent(CarsIntent.Read) }
         val store = ViewModelStore().also { it.put("cars", vm) }
         try {
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(strings.getString(SharedR.string.error_network_timeout), vm.stateFlow.value.loadFailure)
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
            }
            assertOneLog("<-CarsViewModel")
         } finally { store.clear(); Alog.reset() }
      }

   @Test fun testDriveList_threeFailedSources_produceOnePersistentErrorAndOneLog() =
      runTest(dispatcher.testDispatcher) {
         Alog.set(useAndroidLog = true)
         ShadowLog.clear()
         val vm = TDrivesViewModel(TDriveReadModel(drives, persons, cars, dispatcher.testDispatcher),
            TDriveUcDelete(drives), strings, timing, EffectDelegate()).also { it.onIntent(TDrivesIntent.Read) }
         val store = ViewModelStore().also { it.put("drives", vm) }
         try {
            vm.effects.test {
               advanceUntilIdle()
               assertEquals(strings.getString(SharedR.string.error_network_timeout), vm.stateFlow.value.loadFailure)
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
            }
            assertOneLog("<-TDrivesViewModel")
         } finally { store.clear(); Alog.reset() }
      }

   private fun assertOneLog(tag: String) {
      val errors = ShadowLog.getLogsForTag(tag).filter { it.type == Log.ERROR }
      assertEquals(1, errors.size)
      assertSame(failure, errors.single().throwable)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Ein Screen kombiniert mehrere Quellen, behandelt aber einen persistenten Ladezustand.
 * - Mehrere zusammenhängende Request-Fehler erzeugen keine mehrfachen Error-Effects.
 * - Genau ein Log erhält die unveränderte ursprüngliche Ursache.
 */
