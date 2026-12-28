package de.rogallab.mobile.validation.domain.usecases

import android.app.Application
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.FakeImageFileStorage
import de.rogallab.mobile.testing.FakeImageRepository
import de.rogallab.mobile.testing.FakePersonRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric provides android.util.Log for the logged deletion failure.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonUcSaveValidationTest {
   private val _events = mutableListOf<String>()
   private val _people = FakePersonRepository()
   private val _images = FakeImageRepository()
   private val _storage = FakeImageFileStorage()
   private val _ada = Person(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/images/ada.jpg",
   )

   // The wrappers record the order of upload, person request and deletion.
   private val _recordingPeople = object : IPersonRepository by _people {
      override suspend fun create(person: Person): Result<Unit> {
         _events += "create"
         return _people.create(person)
      }
   }
   private val _recordingImages = object : IImageRepository {
      override suspend fun upload(imagePath: String): Result<String> {
         _events += "upload"
         return _images.upload(imagePath)
      }
   }
   private val _recordingStorage = object : IImageFileStorage by _storage {
      override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
         _events += "delete:$imagePath"
         return _storage.deleteImageFromAppStorage(imagePath)
      }
   }
   private val _save = PersonUcSave(
      _personRepository = _recordingPeople,
      _imageRepository = _recordingImages,
      _imageFileStorage = _recordingStorage,
   )

   @Test fun deletesTheLocalFileOnlyAfterASuccessfulSave() = runTest {
      _save(_ada, isNew = true).getOrThrow()

      assertEquals(listOf("upload", "create", "delete:/images/ada.jpg"), _events)
   }

   @Test fun keepsTheLocalFileAfterAFailedPersonRequest_andRetryUploadsAgain() = runTest {
      _people.createResult = Result.failure(IllegalStateException("write failed"))
      assertTrue(_save(_ada, isNew = true).isFailure)
      assertTrue(_storage.deletedPaths.isEmpty())

      _people.createResult = Result.success(Unit)
      _save(_ada, isNew = true).getOrThrow()

      // The second attempt uploads the kept file again.
      assertEquals(listOf("/images/ada.jpg", "/images/ada.jpg"), _images.uploaded)
      assertEquals(listOf<String?>("/images/ada.jpg"), _storage.deletedPaths)
   }

   @Test fun aFailedDeletionDoesNotChangeTheResult() = runTest {
      _storage.deleteResult = Result.failure(IllegalStateException("delete failed"))

      val result = _save(_ada, isNew = true)

      assertTrue(result.isSuccess)
      assertEquals(1, _people.created.size)
   }

   @Test fun cancellationPropagatesWithoutFurtherSteps() = runTest {
      val cancelled = CancellationException("cancelled")
      val cancellingImages = object : IImageRepository {
         override suspend fun upload(imagePath: String): Result<String> = throw cancelled
      }
      val cancellingSave = PersonUcSave(
         _personRepository = _people,
         _imageRepository = cancellingImages,
         _imageFileStorage = _storage,
      )

      try {
         cancellingSave(_ada, isNew = true)
         fail("Cancellation must propagate")
      }
      catch (exception: CancellationException) {
         assertSame(cancelled, exception)
      }
      assertTrue(_people.created.isEmpty())
      assertTrue(_storage.deletedPaths.isEmpty())
   }
}
