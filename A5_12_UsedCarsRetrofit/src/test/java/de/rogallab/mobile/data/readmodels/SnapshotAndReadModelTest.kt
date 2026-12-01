package de.rogallab.mobile.data.readmodels

import android.app.Application
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.data.remote.dtos.*
import de.rogallab.mobile.data.repositories.*
import de.rogallab.mobile.data.mapping.*
import de.rogallab.mobile.domain.entities.*
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.testing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.SerializationException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SnapshotAndReadModelTest {
   private class Fixture {
      var people = listOf(FakePersonWebservice.personDto("p1"), FakePersonWebservice.personDto("p2"))
      var cars = listOf(FakeCarWebservice.carDto(), FakeCarWebservice.carDto().copy(id = "c2"))
      var drives = listOf("t1", "t2").map {
         TDriveDto(it, "p1", "c1", Instant.parse("2026-11-29T12:00:00Z"), false)
      }
      var personGets = 0
      var carGets = 0
      var driveGets = 0
      var personWrites = 0
      var carWrites = 0
      var driveWrites = 0
      var sellerGets = 0
      var personFailure: Throwable? = null
      var carFailure: Throwable? = null
      var driveFailure: Throwable? = null
      var beforePeople: suspend () -> Unit = {}
      var beforeCars: suspend () -> Unit = {}
      var beforeDrives: suspend () -> Unit = {}

      private val personWeb = object : IPersonWebservice by FakePersonWebservice() {
         override suspend fun getAll(): List<PersonDto> {
            personGets++
            val snapshot = people.toList()
            beforePeople()
            personFailure?.let { throw it }
            return snapshot
         }
         override suspend fun getById(id: String) = people.first { it.id == id }
         override suspend fun create(person: PersonDto): PersonDto {
            personWrites++
            people = people + person
            return person
         }
         override suspend fun update(id: String, person: PersonDto): PersonDto {
            personWrites++
            people = people.filterNot { it.id == id } + person
            return person
         }
         override suspend fun deleteImage(id: String) = people.first { it.id == id }
      }
      private val carWeb = object : ICarWebservice by FakeCarWebservice() {
         override suspend fun getAll(): List<CarDto> {
            carGets++
            val snapshot = cars.toList()
            beforeCars()
            carFailure?.let { throw it }
            return snapshot
         }
         override suspend fun getById(id: String) = cars.first { it.id == id }
         override suspend fun getByPersonId(id: String): List<CarDto> {
            sellerGets++
            return cars.filter { it.personId == id }
         }
         override suspend fun create(car: CarDto): CarDto {
            carWrites++
            cars = cars + car
            return car
         }
         override suspend fun update(id: String, car: CarDto): CarDto {
            carWrites++
            cars = cars.filterNot { it.id == id } + car
            return car
         }
      }
      private val driveWeb = object : ITDriveWebservice by FakeTDriveWebservice() {
         override suspend fun getAll(): List<TDriveDto> {
            driveGets++
            val snapshot = drives.toList()
            beforeDrives()
            driveFailure?.let { throw it }
            return snapshot
         }
         override suspend fun getById(id: String) = drives.first { it.id == id }
         override suspend fun create(tDrive: TDriveDto): TDriveDto {
            driveWrites++
            drives = drives + tDrive
            return tDrive
         }
         override suspend fun update(id: String, tDrive: TDriveDto): TDriveDto {
            driveWrites++
            drives = drives.filterNot { it.id == id } + tDrive
            return tDrive
         }
      }
      val persons = PersonRepository(personWeb, NetworkExceptionMapper())
      val vehicles = CarRepository(carWeb, NetworkExceptionMapper())
      val testDrives = TDriveRepository(driveWeb, NetworkExceptionMapper())
   }

   @Test fun allProjections_shareTheThreeSnapshots_withoutAdditionalGets() = runTest {
      val f = Fixture()
      val dispatcher = UnconfinedTestDispatcher(testScheduler)
      val people = PersonReadModel(f.persons, dispatcher)
      val cars = CarReadModel(f.vehicles, f.persons, dispatcher)
      val drives = TDriveReadModel(f.testDrives, f.persons, f.vehicles, dispatcher)
      assertEquals(2, people.observeListItems().first().getOrThrow().size)
      people.observeSelectItems().first().getOrThrow()
      cars.observeSelectItems().first().getOrThrow()
      assertEquals("Ada Lovelace", cars.observeListItems().first().getOrThrow().first().sellerFullName)
      assertEquals("Ada Lovelace", drives.observeListItems().first().getOrThrow().first().driverFullName)
      assertEquals(listOf(1, 1, 1), listOf(f.personGets, f.carGets, f.driveGets))
      assertEquals(2, cars.findBySellerId("p1").getOrThrow().size)
      assertEquals(1, f.sellerGets)
      assertEquals(1, f.carGets)
   }

   @Test fun nameChanges_updateAllDependentProjections_withoutRequestsForEachRow() = runTest {
      val f = Fixture()
      val dispatcher = UnconfinedTestDispatcher(testScheduler)
      val carNames = mutableListOf<String?>()
      val driveNames = mutableListOf<Pair<String, String>>()
      backgroundScope.launch(dispatcher) {
         CarReadModel(f.vehicles, f.persons, dispatcher).observeListItems().collect {
            carNames += it.getOrThrow().first().sellerFullName
         }
      }
      backgroundScope.launch(dispatcher) {
         TDriveReadModel(f.testDrives, f.persons, f.vehicles, dispatcher).observeListItems().collect {
            driveNames += it.getOrThrow().first().let { it.driverFullName to it.carDisplayName }
         }
      }
      runCurrent()
      f.persons.update(f.people.first().toPerson().copy(firstName = "Grace", lastName = "Hopper")).getOrThrow()
      f.vehicles.update(f.cars.first().toCar().copy(model = "Panda")).getOrThrow()
      runCurrent()
      assertEquals("Grace Hopper", carNames.last())
      assertEquals("Grace Hopper" to "Fiat Panda", driveNames.last())
      assertEquals(listOf(1, 1, 1), listOf(f.personGets, f.carGets, f.driveGets))
   }

   @Test fun leftJoin_keepsCarsWithoutASeller() = runTest {
      val f = Fixture()
      f.cars = listOf(f.cars.first().copy(personId = "missing"))
      val item = CarReadModel(f.vehicles, f.persons, UnconfinedTestDispatcher(testScheduler))
         .observeListItems().first().getOrThrow().single()
      assertEquals("c1", item.id)
      assertNull(item.sellerFullName)
   }

   @Test fun missingRequiredTestDriveReference_isAFailure() = runTest {
      val f = Fixture()
      f.drives = listOf(f.drives.first().copy(personId = "missing"))
      val result = TDriveReadModel(f.testDrives, f.persons, f.vehicles,
         UnconfinedTestDispatcher(testScheduler)).observeListItems().first()
      assertTrue(result.exceptionOrNull() is IllegalArgumentException)
   }

   @Test fun initialProjection_waitsForAllRequiredSources() = runTest {
      val f = Fixture()
      val gate = CompletableDeferred<Unit>()
      f.beforePeople = { gate.await() }
      val results = mutableListOf<Result<List<de.rogallab.mobile.domain.readmodels.CarListItem>>>()
      backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
         CarReadModel(f.vehicles, f.persons, UnconfinedTestDispatcher(testScheduler))
            .observeListItems().collect { results += it }
      }
      runCurrent()
      assertTrue(results.isEmpty())
      gate.complete(Unit)
      runCurrent()
      assertEquals(1, results.size)
      assertEquals("Ada Lovelace", results.single().getOrThrow().first().sellerFullName)
   }

   @Test fun retry_refreshesOnlyTheFailedSource_andPreservesSuccessfulSources() = runTest {
      val f = Fixture()
      f.personFailure = SerializationException("invalid JSON")
      val model = TDriveReadModel(f.testDrives, f.persons, f.vehicles, UnconfinedTestDispatcher(testScheduler))
      assertSame(f.personFailure, model.observeListItems().first().exceptionOrNull())
      f.personFailure = null
      assertEquals(2, model.observeListItems().first().getOrThrow().size)
      assertEquals(listOf(2, 1, 1), listOf(f.personGets, f.carGets, f.driveGets))
   }

   @Test fun personConcurrentLoads_shareOneRequestAndFailure_thenRetry() = runTest {
      val f = Fixture()
      val gate = CompletableDeferred<Unit>()
      f.beforePeople = { gate.await() }
      val failure = SerializationException("invalid response")
      f.personFailure = failure
      val first = async { f.persons.observeAll().first() }
      val second = async { f.persons.observeAll().first() }
      runCurrent()
      assertEquals(1, f.personGets)
      gate.complete(Unit)
      assertSame(failure, first.await().exceptionOrNull())
      assertSame(failure, second.await().exceptionOrNull())
      f.personFailure = null
      assertEquals(2, f.persons.observeAll().first().getOrThrow().size)
      assertEquals(2, f.personGets)
   }

   @Test fun personRefreshFailure_thenWrite_preservesUnrelatedCachedRecords() = runTest {
      val f = Fixture()
      val observed = mutableListOf<List<Person>>()
      backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
         f.persons.observeAll().collect { observed += it.getOrThrow() }
      }
      val before = observed.last()
      f.personFailure = java.io.IOException("offline")
      assertTrue(f.persons.refresh().isFailure)
      assertEquals(before, observed.last())
      f.persons.create(f.people.first().toPerson().copy(id = "p3")).getOrThrow()
      assertEquals(before.map { it.id }.toSet() + "p3", observed.last().map { it.id }.toSet())
   }

   @Test fun personLateRefresh_cannotOverwriteANewerWrite() = runTest {
      val f = Fixture()
      f.persons.observeAll().first().getOrThrow()
      val gate = CompletableDeferred<Unit>()
      f.beforePeople = { gate.await() }
      val refresh = async { f.persons.refresh() }
      runCurrent()
      val write = async { f.persons.update(f.people.first().toPerson().copy(firstName = "New")) }
      runCurrent()
      assertEquals(0, f.personWrites)
      gate.complete(Unit)
      refresh.await().getOrThrow()
      write.await().getOrThrow()
      assertEquals("New", f.persons.observeAll().first().getOrThrow().first { it.id == "p1" }.firstName)
      assertEquals(2, f.personGets)
   }

   @Test fun carConcurrentLoads_shareOneRequestAndFailure_thenRetry() = runTest {
      val f = Fixture()
      val gate = CompletableDeferred<Unit>()
      f.beforeCars = { gate.await() }
      val failure = SerializationException("invalid response")
      f.carFailure = failure
      val first = async { f.vehicles.observeAll().first() }
      val second = async { f.vehicles.observeAll().first() }
      runCurrent()
      assertEquals(1, f.carGets)
      gate.complete(Unit)
      assertSame(failure, first.await().exceptionOrNull())
      assertSame(failure, second.await().exceptionOrNull())
      f.carFailure = null
      assertEquals(2, f.vehicles.observeAll().first().getOrThrow().size)
      assertEquals(2, f.carGets)
   }

   @Test fun carRefreshFailure_thenWrite_preservesUnrelatedCachedRecords() = runTest {
      val f = Fixture()
      val observed = mutableListOf<List<Car>>()
      backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
         f.vehicles.observeAll().collect { observed += it.getOrThrow() }
      }
      val before = observed.last()
      f.carFailure = java.io.IOException("offline")
      assertTrue(f.vehicles.refresh().isFailure)
      assertEquals(before, observed.last())
      f.vehicles.create(f.cars.first().toCar().copy(id = "c3")).getOrThrow()
      assertEquals(before.map { it.id }.toSet() + "c3", observed.last().map { it.id }.toSet())
   }

   @Test fun carLateRefresh_cannotOverwriteANewerWrite() = runTest {
      val f = Fixture()
      f.vehicles.observeAll().first().getOrThrow()
      val gate = CompletableDeferred<Unit>()
      f.beforeCars = { gate.await() }
      val refresh = async { f.vehicles.refresh() }
      runCurrent()
      val write = async { f.vehicles.update(f.cars.first().toCar().copy(model = "New")) }
      runCurrent()
      assertEquals(0, f.carWrites)
      gate.complete(Unit)
      refresh.await().getOrThrow()
      write.await().getOrThrow()
      assertEquals("New", f.vehicles.observeAll().first().getOrThrow().first { it.id == "c1" }.model)
      assertEquals(2, f.carGets)
   }

   @Test fun tdriveConcurrentLoads_shareOneRequestAndFailure_thenRetry() = runTest {
      val f = Fixture()
      val gate = CompletableDeferred<Unit>()
      f.beforeDrives = { gate.await() }
      val failure = SerializationException("invalid response")
      f.driveFailure = failure
      val first = async { f.testDrives.observeAll().first() }
      val second = async { f.testDrives.observeAll().first() }
      runCurrent()
      assertEquals(1, f.driveGets)
      gate.complete(Unit)
      assertSame(failure, first.await().exceptionOrNull())
      assertSame(failure, second.await().exceptionOrNull())
      f.driveFailure = null
      assertEquals(2, f.testDrives.observeAll().first().getOrThrow().size)
      assertEquals(2, f.driveGets)
   }

   @Test fun tdriveRefreshFailure_thenWrite_preservesUnrelatedCachedRecords() = runTest {
      val f = Fixture()
      val observed = mutableListOf<List<TDrive>>()
      backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
         f.testDrives.observeAll().collect { observed += it.getOrThrow() }
      }
      val before = observed.last()
      f.driveFailure = java.io.IOException("offline")
      assertTrue(f.testDrives.refresh().isFailure)
      assertEquals(before, observed.last())
      f.testDrives.create(f.drives.first().toTestDrive().copy(id = "t3")).getOrThrow()
      assertEquals(before.map { it.id }.toSet() + "t3", observed.last().map { it.id }.toSet())
   }

   @Test fun tdriveLateRefresh_cannotOverwriteANewerWrite() = runTest {
      val f = Fixture()
      f.testDrives.observeAll().first().getOrThrow()
      val gate = CompletableDeferred<Unit>()
      f.beforeDrives = { gate.await() }
      val refresh = async { f.testDrives.refresh() }
      runCurrent()
      val write = async { f.testDrives.update(f.drives.first().toTestDrive().copy(isCompleted = true)) }
      runCurrent()
      assertEquals(0, f.driveWrites)
      gate.complete(Unit)
      refresh.await().getOrThrow()
      write.await().getOrThrow()
      assertEquals(true, f.testDrives.observeAll().first().getOrThrow().first { it.id == "t1" }.isCompleted)
      assertEquals(2, f.driveGets)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Kontrollierte Webservices prüfen Projektionen und Request-Zahlen ohne Server.
 * - Ein Gate hält GET-Antworten zurück und macht Refresh-/Schreibreihenfolgen deterministisch.
 * - Die Tests sichern Bestanderhaltung, gemeinsamen Retry und relationale Namen ab.
 * - Nicht-atomare Bildoperationen und deren weitergehende Kompensation gehören zu WP6.
 */
