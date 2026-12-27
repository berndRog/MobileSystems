package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.FakeCarRepository
import de.rogallab.mobile.testing.FakeImageFileStorage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CarUcSaveCourseTest {
   private val events = mutableListOf<String>()
   private val repository = FakeCarRepository()
   private val a = "/images/a.jpg"
   private val b = "/images/b.jpg"
   private val existing = "https://example.test/old.jpg"
   private val car = Car(
      manufacturer = "Ford",
      model = "Focus",
      imagePaths = listOf(a, existing, b),
      id = "c1",
   )
   private var failUpload = false

   private val save = CarUcSave(
      _carRepository = object : ICarRepository by repository {
         override suspend fun create(car: Car): Result<Unit> {
            events += "POST"
            return repository.create(car)
         }
         override suspend fun update(car: Car): Result<Unit> {
            events += "PUT"
            return repository.update(car)
         }
      },
      _imageRepository = object : IImageRepository {
         override suspend fun upload(imagePath: String): Result<String> {
            events += "upload $imagePath"
            return if (failUpload && imagePath == b) Result.failure(IllegalStateException("upload failed"))
            else Result.success(url(imagePath))
         }
      },
      _imageFileStorage = object : IImageFileStorage by FakeImageFileStorage() {
         override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
            events += "delete $imagePath"
            return Result.success(Unit)
         }
      },
   )

   @Test fun createUploadsInOrderThenSavesAndCleansUp() = runTest {
      save(car = car, isNew = true).getOrThrow()
      assertEquals(listOf("upload $a", "upload $b", "POST", "delete $a", "delete $b"), events)
      assertEquals(listOf(url(a), existing, url(b)), repository.created.single().imagePaths)
   }

   @Test fun failedUploadPreventsTheCarRequestAndRetryUploadsAllLocalImages() = runTest {
      failUpload = true
      assertTrue(save(car = car, isNew = false).isFailure)
      assertEquals(listOf("upload $a", "upload $b"), events)
      assertTrue(repository.updated.isEmpty())

      failUpload = false
      events.clear()
      save(car = car, isNew = false).getOrThrow()
      assertEquals(listOf("upload $a", "upload $b", "PUT", "delete $a", "delete $b"), events)
      assertEquals(listOf(url(a), existing, url(b)), repository.updated.single().imagePaths)
   }

   @Test fun failedWriteKeepsTheLocalFiles() = runTest {
      val failure = IllegalStateException("write failed")
      repository.updateResult = Result.failure(failure)
      assertSame(failure, save(car = car, isNew = false).exceptionOrNull())
      assertEquals(listOf("upload $a", "upload $b", "PUT"), events)
   }

   private fun url(path: String) = "https://example.test/" + path.substringAfterLast('/')
}
