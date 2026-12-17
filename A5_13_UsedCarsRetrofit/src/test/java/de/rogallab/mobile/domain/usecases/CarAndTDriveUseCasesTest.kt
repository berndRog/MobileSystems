package de.rogallab.mobile.domain.usecases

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
   private val car = Car(id = "c1", manufacturer = "Ford", model = "Focus", personId = "p1",
      imagePaths = listOf("https://example.test/original.jpg", "/images/a.jpg", "/images/b.jpg"))

   @Before fun setUp() { Alog.set(useAndroidLog = false) }
   @After fun tearDown() { Alog.reset() }

   @Test fun successfulCarSaves_cleanupAllLocalUploads_thenCommitTheSharedSession() = runTest {
      for (create in listOf(true, false)) {
         val repository = FakeCarRepository()
         val storage = FakeImageFileStorage()
         val edit = FakeImageEdit()
         val images = FakeImageRepository()
         val result = if (create) CarUcCreate(repository, edit, storage, images)(car)
            else CarUcUpdate(repository, edit, storage, images)(car)
         result.getOrThrow()
         assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), storage.deletedPaths)
         assertEquals(1, edit.commitCount)
         assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), images.uploaded)
         val saved = car.copy(imagePaths = listOf(
            "https://example.test/original.jpg",
            images.uploadResult.getOrThrow(),
            images.uploadResult.getOrThrow(),
         ))
         assertEquals(listOf(saved), if (create) repository.created else repository.updated)
      }
   }

   @Test fun failedOrThrownCarPersistence_keepsTransportFilesAndPreservesCause() = runTest {
      val cause = java.io.IOException("technical")
      val failure = HttpRequestException(409, "technical conflict", cause)
      for (create in listOf(true, false)) for (throws in listOf(true, false)) {
         val repository = object : ICarRepository by FakeCarRepository() {
            override suspend fun create(car: Car): Result<Unit> {
               if (throws) throw failure
               return Result.failure(failure)
            }
            override suspend fun update(car: Car) = create(car)
         }
         val storage = FakeImageFileStorage()
         val edit = FakeImageEdit()
         val result = if (create) CarUcCreate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository())(car)
            else CarUcUpdate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository())(car)
         assertSame(failure, result.exceptionOrNull())
         assertSame(cause, result.exceptionOrNull()?.cause)
         assertTrue(storage.deletedPaths.isEmpty())
         assertEquals(0, edit.commitCount)
      }
   }

   @Test fun cancelledCarSave_isRethrownWithoutCleanupOrCommit() = runTest {
      val failure = CancellationException("cancelled")
      for (create in listOf(true, false)) {
         val repository = FakeCarRepository().apply {
            createResult = Result.failure(failure)
            updateResult = Result.failure(failure)
         }
         val storage = FakeImageFileStorage()
         val edit = FakeImageEdit()
         try {
            if (create) CarUcCreate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository())(car)
            else CarUcUpdate(repository, edit, storage, de.rogallab.mobile.testing.FakeImageRepository())(car)
            fail("Cancellation must propagate")
         } catch (actual: CancellationException) { assertSame(failure, actual) }
         assertTrue(storage.deletedPaths.isEmpty())
         assertEquals(0, edit.commitCount)
      }
   }

   @Test fun carDelete_sendsOnlyTheIdWithoutLoadingTheCar() = runTest {
      val repository = FakeCarRepository(listOf(car))
      CarUcDelete(repository)(car.id).getOrThrow()
      assertEquals(emptyList<String>(), repository.findCalls)
      assertEquals(listOf(car.id), repository.removeCalls)
      assertEquals(listOf(car), repository.removed)
   }

   @Test fun rejectedCarDelete_keepsEveryFileAndTheOriginalFailure() = runTest {
      val failure = HttpRequestException(409, "referenced by a test drive")
      val repository = FakeCarRepository(listOf(car)).apply { removeResult = Result.failure(failure) }
      val storage = FakeImageFileStorage()
      assertSame(failure, CarUcDelete(repository)(car.id).exceptionOrNull())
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
      val edit = FakeImageEdit()
      CarUcUpdate(FakeCarRepository(), edit, storage, FakeImageRepository())(car).getOrThrow()
      assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), attempted)
      assertEquals(1, edit.commitCount)
   }

   @Test fun testDriveDelete_sendsOnlyTheId_andPreservesFailuresAndCancellation() = runTest {
      val drive = TDrive("t1", "p1", "c1", Instant.parse("2026-11-29T12:00:00Z"), false)
      val repository = FakeTDriveRepository(listOf(drive))
      TDriveUcDelete(repository)(drive.id).getOrThrow()
      assertTrue(repository.findCalls.isEmpty())
      assertEquals(listOf("t1"), repository.removeCalls)
      assertEquals(listOf(drive), repository.removed)
      val notFound = HttpRequestException(404, "missing")
      repository.removeResult = Result.failure(notFound)
      assertSame(notFound, TDriveUcDelete(repository)("missing").exceptionOrNull())
      val cancellation = CancellationException("delete cancelled")
      repository.removeResult = Result.failure(cancellation)
      try {
         TDriveUcDelete(repository)("t1")
         fail("Cancellation must propagate")
      } catch (actual: CancellationException) { assertSame(cancellation, actual) }
      assertEquals(listOf(drive), repository.removed)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Serverpersistenz kommt vor lokalem Transport-Cleanup und Session-Commit.
 * - Fehler erhalten Ursache und Dateien; Cancellation bleibt Kontrollfluss.
 * - Delete sendet die ID. Der Server prüft die Beziehungen.
 * - HTTP(S)-URLs gehören dem Server und werden nie lokal gelöscht.
 */
