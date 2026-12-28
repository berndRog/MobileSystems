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
   private val _calls = mutableListOf<String>()
   private val _people = FakePersonRepository()
   private val _cars = FakeCarRepository()
   private val _drives = FakeTDriveRepository()
   private val _storage = FakeImageFileStorage()
   private val _images = FakeImageRepository()
   private var _count = 0

   private val _seed = SeedApi(
      _personWeb = object : IPersonWebservice by FakePersonWebservice() {
         override suspend fun countAll(): Int {
            _calls += "count"
            return _count
         }
      },
      _seed = Seed(_storage),
      _personUcSave = PersonUcSave(object : IPersonRepository by _people {
         override suspend fun create(person: Person): Result<Unit> {
            _calls += "person"
            return _people.create(person)
         }
      }, _images, _storage),
      _carUcSave = CarUcSave(object : ICarRepository by _cars {
         override suspend fun create(car: Car): Result<Unit> {
            _calls += "car"
            return _cars.create(car)
         }
      }, _images, _storage),
      _tDriveRepository = object : ITDriveRepository by _drives {
         override suspend fun create(tDrive: TDrive): Result<Unit> {
            _calls += "drive"
            return _drives.create(tDrive)
         }
      },
   )

   @Test fun aNonEmptyServerOnlyReadsThePersonCount() = runTest {
      _count = 1
      _seed.seed()
      assertEquals(listOf("count"), _calls)
      assertTrue(_images.uploaded.isEmpty())
   }

   @Test fun seedWritesPeopleCarsAndDrivesInDependencyOrder() = runTest {
      _seed.seed()
      assertTrue(_people.created.isNotEmpty())
      assertTrue(_cars.created.isNotEmpty())
      assertTrue(_drives.created.isNotEmpty())
      assertEquals(listOf("count", "person", "car", "drive"), _calls.distinct())
      assertEquals(_calls.sortedBy(listOf("count", "person", "car", "drive")::indexOf), _calls)
      assertTrue(_cars.created.flatMap { it.imagePaths }.all { it == FakeImageRepository.IMAGE_URL })
      assertTrue(_images.uploaded.isNotEmpty())
   }

   @Test fun testDrivesAreRelativeToTheLocalDay() {
      val berlin = TimeZone.of("Europe/Berlin")
      // 23:30 UTC is already 00:30 on the next day in Berlin.
      val now = Instant.parse("2026-12-17T23:30:00Z")

      val tDrives = Seed(_storage).createsTestDriveDtos(now = now, timeZone = berlin)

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
      _cars.createResult = Result.failure(IllegalStateException("offline"))
      _seed.seed()
      assertEquals(1, _calls.count { it == "car" })
      assertTrue(_people.created.isNotEmpty())
      assertTrue(_people.removed.isEmpty())
      assertTrue(_drives.created.isEmpty())
   }
}
