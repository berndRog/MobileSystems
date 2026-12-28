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
   private val _events = mutableListOf<String>()
   private val _repository = FakeCarRepository()
   private val _a = "/images/a.jpg"
   private val _b = "/images/b.jpg"
   private val _existing = "https://example.test/old.jpg"
   private val _car = Car(
      manufacturer = "Ford",
      model = "Focus",
      imagePaths = listOf(_a, _existing, _b),
      id = "c1",
   )
   private var _failUpload = false

   private val _save = CarUcSave(
      _carRepository = object : ICarRepository by _repository {
         override suspend fun create(car: Car): Result<Unit> {
            _events += "POST"
            return _repository.create(car)
         }
         override suspend fun update(car: Car): Result<Unit> {
            _events += "PUT"
            return _repository.update(car)
         }
      },
      _imageRepository = object : IImageRepository {
         override suspend fun upload(imagePath: String): Result<String> {
            _events += "upload $imagePath"
            return if (_failUpload && imagePath == _b) Result.failure(IllegalStateException("upload failed"))
            else Result.success(url(imagePath))
         }
      },
      _imageFileStorage = object : IImageFileStorage by FakeImageFileStorage() {
         override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
            _events += "delete $imagePath"
            return Result.success(Unit)
         }
      },
   )

   @Test fun createUploadsInOrderThenSavesAndCleansUp() = runTest {
      _save(car = _car, isNew = true).getOrThrow()
      assertEquals(listOf("upload $_a", "upload $_b", "POST", "delete $_a", "delete $_b"), _events)
      assertEquals(listOf(url(_a), _existing, url(_b)), _repository.created.single().imagePaths)
   }

   @Test fun failedUploadPreventsTheCarRequestAndRetryUploadsAllLocalImages() = runTest {
      _failUpload = true
      assertTrue(_save(car = _car, isNew = false).isFailure)
      assertEquals(listOf("upload $_a", "upload $_b"), _events)
      assertTrue(_repository.updated.isEmpty())

      _failUpload = false
      _events.clear()
      _save(car = _car, isNew = false).getOrThrow()
      assertEquals(listOf("upload $_a", "upload $_b", "PUT", "delete $_a", "delete $_b"), _events)
      assertEquals(listOf(url(_a), _existing, url(_b)), _repository.updated.single().imagePaths)
   }

   @Test fun failedWriteKeepsTheLocalFiles() = runTest {
      val failure = IllegalStateException("write failed")
      _repository.updateResult = Result.failure(failure)
      assertSame(failure, _save(car = _car, isNew = false).exceptionOrNull())
      assertEquals(listOf("upload $_a", "upload $_b", "PUT"), _events)
   }

   private fun url(path: String) = "https://example.test/" + path.substringAfterLast('/')
}
