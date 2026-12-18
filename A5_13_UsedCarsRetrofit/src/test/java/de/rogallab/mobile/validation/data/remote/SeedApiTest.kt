package de.rogallab.mobile.validation.data.remote

import android.app.Application
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.usecases.CarUcSave
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.testing.*
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SeedApiTest {
   private val calls = mutableListOf<String>()
   private val people = FakePersonRepository()
   private val cars = FakeCarRepository()
   private val drives = FakeTDriveRepository()
   private val storage = FakeImageFileStorage()
   private val images = FakeImageRepository()
   private var count = 0

   private val seed = SeedApi(
      _personWeb = object : IPersonWebservice by FakePersonWebservice() {
         override suspend fun countAll(): Int {
            calls += "count"
            return count
         }
      },
      _seed = Seed(storage),
      _personUcSave = PersonUcSave(object : IPersonRepository by people {
         override suspend fun create(person: Person): Result<Unit> {
            calls += "person"
            return people.create(person)
         }
      }, images, storage),
      _carUcSave = CarUcSave(object : ICarRepository by cars {
         override suspend fun create(car: Car): Result<Unit> {
            calls += "car"
            return cars.create(car)
         }
      }, images, storage),
      _tDriveRepository = object : ITDriveRepository by drives {
         override suspend fun create(tDrive: TDrive): Result<Unit> {
            calls += "drive"
            return drives.create(tDrive)
         }
      },
   )

   @Test fun aNonEmptyServerOnlyReadsThePersonCount() = runTest {
      count = 1
      seed.seed()
      assertEquals(listOf("count"), calls)
      assertTrue(images.uploaded.isEmpty())
   }

   @Test fun seedWritesPeopleCarsAndDrivesInDependencyOrder() = runTest {
      seed.seed()
      assertTrue(people.created.isNotEmpty())
      assertTrue(cars.created.isNotEmpty())
      assertTrue(drives.created.isNotEmpty())
      assertEquals(listOf("count", "person", "car", "drive"), calls.distinct())
      assertEquals(calls.sortedBy(listOf("count", "person", "car", "drive")::indexOf), calls)
      assertTrue(cars.created.flatMap { it.imagePaths }.all { it == FakeImageRepository.IMAGE_URL })
      assertTrue(images.uploaded.isNotEmpty())
   }

   @Test fun testDrivesAreRelativeToTheLocalDay() {
      val berlin = TimeZone.of("Europe/Berlin")
      // 23:30 UTC is already 00:30 on the next day in Berlin.
      val now = Instant.parse("2026-12-17T23:30:00Z")

      val tDrives = Seed(storage).createsTestDriveDtos(now = now, timeZone = berlin)

      assertEquals(
         listOf(
            LocalDateTime(2026, 12, 19, 10, 0) to false,
            LocalDateTime(2026, 12, 20, 14, 30) to false,
            LocalDateTime(2026, 12, 17, 16, 0) to true,
         ),
         tDrives.map { it.start.toLocalDateTime(berlin) to it.isCompleted },
      )
      assertTrue(tDrives.all { it.isCompleted == (it.start < now) })
   }

   @Test fun failureStopsBeforeTheDrivesAndKeepsSavedPeople() = runTest {
      cars.createResult = Result.failure(IllegalStateException("offline"))
      seed.seed()
      assertEquals(1, calls.count { it == "car" })
      assertTrue(people.created.isNotEmpty())
      assertTrue(people.removed.isEmpty())
      assertTrue(drives.created.isEmpty())
   }
}
