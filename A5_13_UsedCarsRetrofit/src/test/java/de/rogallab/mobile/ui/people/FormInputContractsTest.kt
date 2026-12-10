package de.rogallab.mobile.ui.people

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.usecases.*
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.images.ImageEditDelegate
import de.rogallab.mobile.testing.*
import de.rogallab.mobile.ui.people.create_detail.*
import de.rogallab.mobile.ui.cars.input_detail.*
import de.rogallab.mobile.ui.cars.input_detail.comp.CarForm
import de.rogallab.mobile.ui.tdrives.input_detail.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.TimeZone
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FormInputContractsTest {
   @get:Rule val dispatcher = MainDispatcherRule()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

   @Test fun doubleNamesAndOptionalInput_remainRawUntilSave_thenNormalizeInStateAndDomain() =
      runTest(dispatcher.testDispatcher) {
         val repository = FakePersonRepository()
         val edit = FakeImageEdit()
         val storage = FakeImageFileStorage()
         val vm = PersonViewModel(null, repository, FakeCarReadModel(), FakeStringProvider(),
            PersonValidator(context), ImageEditDelegate(edit, storage, ImageSelectionMode.REPLACE, 1),
            PersonUcCreate(repository, edit, storage), PersonUcUpdate(repository, edit, storage),
            EffectDelegate(), AppTiming(delayWrite = 0))
         val store = ViewModelStore().also { it.put("person", vm) }
         try {
            for (prefix in listOf(" ", " A", " An", " Ann", " Anna", " Anna ", " Anna L",
               " Anna Le", " Anna Len", " Anna Lena", " Anna Lena ")) {
               vm.onIntent(PersonIntent.FirstNameChange(prefix))
               vm.onIntent(PersonIntent.LastNameChange(prefix))
               assertEquals(prefix, vm.stateFlow.value.form.firstName)
               assertEquals(prefix, vm.stateFlow.value.form.lastName)
            }
            vm.onIntent(PersonIntent.EmailChange("  "))
            vm.onIntent(PersonIntent.PhoneChange(" "))
            assertEquals("  ", vm.stateFlow.value.form.email)
            assertEquals(" ", vm.stateFlow.value.form.phone)
            vm.onIntent(PersonIntent.Save)
            advanceUntilIdle()
            val saved = repository.created.single()
            assertEquals("Anna Lena", saved.firstName)
            assertEquals("Anna Lena", saved.lastName)
            assertNull(saved.email)
            assertNull(saved.phone)
            assertEquals(saved.toPersonForm(), vm.stateFlow.value.form)
         } finally { store.clear() }
      }

   @Test fun priceInput_isNormalizedBeforeValidation_andChecksIntegerBounds() {
      val validator = CarValidator(context)
      val form = CarForm(manufacturer = " Ford ", model = " Focus ", personId = "p1",
         imagePaths = listOf("https://example.test/car.jpg"))
      for ((input, expected) in listOf("" to null, "  " to null, " 12000 " to 12000,
         "0" to 0, Int.MAX_VALUE.toString() to Int.MAX_VALUE)) {
         val normalized = form.copy(priceInput = input).normalized()
         assertNull(validator.validateCar(normalized))
         val car = normalized.toCar()
         assertEquals(expected, car.price)
         assertEquals("Ford", car.manufacturer)
         assertEquals("Focus", car.model)
      }
      for (input in listOf("-1", "2147483648", "999999999999999999999", "12.5", "abc")) {
         assertNotNull(input, validator.validateCar(form.copy(priceInput = input).normalized()))
      }
   }

   @Test fun localDateTime_roundTripsThroughInstant_andIncompleteFormsRemainInvalid() {
      val validator = TDriveValidator(context)
      val zone = TimeZone.of("Europe/Berlin")
      val form = TDriveForm(personId = "p1", carId = "c1", startInput = " 29.11.2026 15:30 ")
      val normalized = form.normalized()
      assertNull(validator.validateTDrive(normalized))
      val drive = normalized.toTDrive(zone)
      assertEquals(Instant.parse("2026-11-29T14:30:00Z"), drive.start)
      assertEquals(normalized, drive.toTDriveForm(zone))
      assertNotNull(validator.validateTDrive(form.copy(personId = null)))
      assertNotNull(validator.validateTDrive(form.copy(carId = null)))
      for (invalid in listOf("", "31.02.2026 15:30", "2026-11-29T15:30")) {
         assertNotNull(validator.validateTDrive(form.copy(startInput = invalid)))
      }
   }

   @Test fun carSave_preservesRawInputUntilSave_andDefensivelyCopiesTheImageSnapshot() =
      runTest(dispatcher.testDispatcher) {
         val paths = mutableListOf("https://example.test/original.jpg")
         val entity = Car(id = "c1", manufacturer = "Ford", model = "Focus", personId = "p1",
            imagePaths = paths)
         val repository = FakeCarRepository(listOf(entity))
         val edit = FakeImageEdit()
         val storage = FakeImageFileStorage()
         val vm = CarViewModel("c1", repository, FakePersonRepository(), FakeStringProvider(),
            CarValidator(context), ImageEditDelegate(edit, storage, ImageSelectionMode.APPEND, MAX_CAR_IMAGE_COUNT),
            CarUcCreate(repository, edit, storage), CarUcUpdate(repository, edit, storage),
            EffectDelegate(), AppTiming(delayRead = 0, delayWrite = 50))
         val store = ViewModelStore().also { it.put("car", vm) }
         try {
            advanceUntilIdle()
            vm.onIntent(CarIntent.PriceChanged(" 12000 "))
            assertEquals(" 12000 ", vm.stateFlow.value.form.priceInput)
            vm.onIntent(CarIntent.Save)
            assertTrue(vm.stateFlow.value.isSaving)
            assertEquals("12000", vm.stateFlow.value.form.priceInput)
            paths += "https://example.test/late.jpg"
            advanceUntilIdle()
            val saved = repository.updated.single()
            assertEquals(12000, saved.price)
            assertEquals(listOf("https://example.test/original.jpg"), saved.imagePaths)
         } finally { store.clear() }
      }
}

/*
 * Didaktik und Lernziele
 *
 * - Rohwerte bleiben bis Save erhalten, einschließlich des Zwischenzustands Anna mit Leerzeichen.
 * - Die normalisierte Form steht vor Validierung und Domain-Konvertierung im UiState.
 * - Zahlen- und Zeitformate besitzen eigene Verträge; lokale Uhrzeit wird explizit in Instant übersetzt.
 * - Die Schreiboperation erhält eine defensive Bildliste statt einer veränderbaren Referenz.
 */
