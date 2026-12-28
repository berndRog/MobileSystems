package de.rogallab.mobile.validation.domain.usecases

import de.rogallab.mobile.domain.usecases.*
import de.rogallab.mobile.domain.entities.*
import de.rogallab.mobile.domain.repositories.*
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.testing.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Test
import kotlin.time.Instant

class CarAndTDriveUseCasesTest {
   private val _car = Car(id = "c1", manufacturer = "Ford", model = "Focus", personId = "p1",
      imagePaths = listOf("https://example.test/original.jpg", "/images/a.jpg", "/images/b.jpg"))

   @Before fun setUp() { Alog.set(useAndroidLog = false) }
   @After fun tearDown() { Alog.reset() }

   @Test fun successfulCarSaves_cleanupAllLocalUploads() = runTest {
      for (create in listOf(true, false)) {
         val repository = FakeCarRepository()
         val storage = FakeImageFileStorage()
         val images = FakeImageRepository()
         val result = CarUcSave(repository, images, storage)(car = _car, isNew = create)
         result.getOrThrow()
         assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), storage.deletedPaths)
         assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), images.uploaded)
         val saved = _car.copy(imagePaths = listOf(
            "https://example.test/original.jpg",
            images.uploadResult.getOrThrow(),
            images.uploadResult.getOrThrow(),
         ))
         assertEquals(listOf(saved), if (create) repository.created else repository.updated)
      }
   }

   @Test fun failedCarPersistence_keepsTransportFilesAndPreservesCause() = runTest {
      val cause = java.io.IOException("technical")
      val failure = HttpRequestException(409, "technical conflict", cause)
      for (create in listOf(true, false)) {
         val repository = object : ICarRepository by FakeCarRepository() {
            override suspend fun create(car: Car): Result<Unit> {
               return Result.failure(failure)
            }
            override suspend fun update(car: Car) = create(car)
         }
         val storage = FakeImageFileStorage()
         val result = CarUcSave(repository, de.rogallab.mobile.testing.FakeImageRepository(), storage)(car = _car, isNew = create)
         assertSame(failure, result.exceptionOrNull())
         assertSame(cause, result.exceptionOrNull()?.cause)
         assertTrue(storage.deletedPaths.isEmpty())
      }
   }

   @Test fun cancelledCarSave_isRethrownWithoutCleanup() = runTest {
      val failure = CancellationException("cancelled")
      for (create in listOf(true, false)) {
         val repository = FakeCarRepository().apply {
            createResult = Result.failure(failure)
            updateResult = Result.failure(failure)
         }
         val storage = FakeImageFileStorage()
         try {
            CarUcSave(repository, de.rogallab.mobile.testing.FakeImageRepository(), storage)(car = _car, isNew = create)
            fail("Cancellation must propagate")
         } catch (actual: CancellationException) { assertSame(failure, actual) }
         assertTrue(storage.deletedPaths.isEmpty())
      }
   }

   @Test fun carDelete_sendsOnlyTheIdWithoutLoadingTheCar() = runTest {
      val repository = FakeCarRepository(listOf(_car))
      repository.remove(_car.id).getOrThrow()
      assertEquals(emptyList<String>(), repository.findCalls)
      assertEquals(listOf(_car.id), repository.removeCalls)
      assertEquals(listOf(_car), repository.removed)
   }

   @Test fun rejectedCarDelete_keepsEveryFileAndTheOriginalFailure() = runTest {
      val failure = HttpRequestException(409, "referenced by a test drive")
      val repository = FakeCarRepository(listOf(_car)).apply { removeResult = Result.failure(failure) }
      val storage = FakeImageFileStorage()
      assertSame(failure, repository.remove(_car.id).exceptionOrNull())
      assertTrue(repository.removed.isEmpty())
      assertTrue(storage.deletedPaths.isEmpty())
   }

   @Test fun individualCleanupFailure_doesNotUndoSuccessfulCarPersistence() = runTest {
      val attempted = mutableListOf<String?>()
      val storage = object : IImageFileStorage by FakeImageFileStorage() {
         override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
            attempted += imagePath
            return if (imagePath == "/images/a.jpg") Result.failure(IllegalStateException("cleanup failed"))
               else Result.success(Unit)
         }
      }
      CarUcSave(FakeCarRepository(), FakeImageRepository(), storage)(car = _car, isNew = false).getOrThrow()
      assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), attempted)
   }

   @Test fun testDriveDelete_sendsOnlyTheId_andPreservesFailuresAndCancellation() = runTest {
      val drive = TDrive("t1", "p1", "c1", Instant.parse("2026-11-29T12:00:00Z"), false)
      val repository = FakeTDriveRepository(listOf(drive))
      repository.remove(drive.id).getOrThrow()
      assertTrue(repository.findCalls.isEmpty())
      assertEquals(listOf("t1"), repository.removeCalls)
      assertEquals(listOf(drive), repository.removed)
      val notFound = HttpRequestException(404, "missing")
      repository.removeResult = Result.failure(notFound)
      assertSame(notFound, repository.remove("missing").exceptionOrNull())
      val cancellation = CancellationException("delete cancelled")
      repository.removeResult = Result.failure(cancellation)
      try {
         repository.remove("t1")
         fail("Cancellation must propagate")
      } catch (actual: CancellationException) { assertSame(cancellation, actual) }
      assertEquals(listOf(drive), repository.removed)
   }
}
