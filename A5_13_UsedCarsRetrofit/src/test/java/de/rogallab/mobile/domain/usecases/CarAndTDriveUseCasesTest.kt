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
         val result = if (create) CarUcCreate(repository, edit, storage)(car)
            else CarUcUpdate(repository, edit, storage)(car)
         result.getOrThrow()
         assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), storage.deletedPaths)
         assertEquals(1, edit.commitCount)
         assertEquals(listOf(car), if (create) repository.created else repository.updated)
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
         val result = if (create) CarUcCreate(repository, edit, storage)(car)
            else CarUcUpdate(repository, edit, storage)(car)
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
            if (create) CarUcCreate(repository, edit, storage)(car)
            else CarUcUpdate(repository, edit, storage)(car)
            fail("Cancellation must propagate")
         } catch (actual: CancellationException) { assertSame(failure, actual) }
         assertTrue(storage.deletedPaths.isEmpty())
         assertEquals(0, edit.commitCount)
      }
   }

   @Test fun carDelete_reloadsById_andCleansOnlyCurrentLocalPathsAfterServerSuccess() = runTest {
      val current = car.copy(imagePaths = listOf("https://example.test/current.jpg", "/images/current.jpg"))
      val repository = FakeCarRepository(listOf(car)).apply { find = { Result.success(current) } }
      val storage = FakeImageFileStorage()
      CarUcDelete(repository, storage)(car.id).getOrThrow()
      assertEquals(listOf(car.id), repository.findCalls)
      assertEquals(listOf(current), repository.removed)
      assertEquals(listOf("/images/current.jpg"), storage.deletedPaths)
   }

   @Test fun rejectedCarDelete_keepsEveryFileAndTheOriginalFailure() = runTest {
      val failure = HttpRequestException(409, "referenced by a test drive")
      val repository = FakeCarRepository(listOf(car)).apply { removeResult = Result.failure(failure) }
      val storage = FakeImageFileStorage()
      assertSame(failure, CarUcDelete(repository, storage)(car.id).exceptionOrNull())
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
      CarUcUpdate(FakeCarRepository(), edit, storage)(car).getOrThrow()
      assertEquals(listOf("/images/a.jpg", "/images/b.jpg"), attempted)
      assertEquals(1, edit.commitCount)
   }

   @Test fun testDriveDelete_usesTheCurrentAggregate_andHandlesMissingOrCancelledLookup() = runTest {
      val drive = TDrive("t1", "p1", "c1", Instant.parse("2026-11-29T12:00:00Z"), false)
      val repository = FakeTDriveRepository(listOf(drive))
      TDriveUcDelete(repository)(drive.id).getOrThrow()
      assertEquals(listOf("t1"), repository.findCalls)
      assertEquals(listOf(drive), repository.removed)
      assertTrue(TDriveUcDelete(repository)("missing").exceptionOrNull() is NoSuchElementException)
      val cancellation = CancellationException("lookup cancelled")
      repository.find = { throw cancellation }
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
 * - Delete lädt den aktuellen Datensatz und bildet keine Server-Kaskaden im Client nach.
 * - HTTP(S)-URLs gehören dem Server und werden nie lokal gelöscht.
 */
