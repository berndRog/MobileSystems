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
   private val events = mutableListOf<String>()
   private val people = FakePersonRepository()
   private val images = FakeImageRepository()
   private val storage = FakeImageFileStorage()
   private val ada = Person(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      imagePath = "/images/ada.jpg",
   )

   // The wrappers record the order of upload, person request and deletion.
   private val recordingPeople = object : IPersonRepository by people {
      override suspend fun create(person: Person): Result<Unit> {
         events += "create"
         return people.create(person)
      }
   }
   private val recordingImages = object : IImageRepository {
      override suspend fun upload(imagePath: String): Result<String> {
         events += "upload"
         return images.upload(imagePath)
      }
   }
   private val recordingStorage = object : IImageFileStorage by storage {
      override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> {
         events += "delete:$imagePath"
         return storage.deleteImageFromAppStorage(imagePath)
      }
   }
   private val save = PersonUcSave(
      _personRepository = recordingPeople,
      _imageRepository = recordingImages,
      _imageFileStorage = recordingStorage,
   )

   @Test fun deletesTheLocalFileOnlyAfterASuccessfulSave() = runTest {
      save(ada, isNew = true).getOrThrow()

      assertEquals(listOf("upload", "create", "delete:/images/ada.jpg"), events)
   }

   @Test fun keepsTheLocalFileAfterAFailedPersonRequest_andRetryUploadsAgain() = runTest {
      people.createResult = Result.failure(IllegalStateException("write failed"))
      assertTrue(save(ada, isNew = true).isFailure)
      assertTrue(storage.deletedPaths.isEmpty())

      people.createResult = Result.success(Unit)
      save(ada, isNew = true).getOrThrow()

      // The second attempt uploads the kept file again.
      assertEquals(listOf("/images/ada.jpg", "/images/ada.jpg"), images.uploaded)
      assertEquals(listOf<String?>("/images/ada.jpg"), storage.deletedPaths)
   }

   @Test fun aFailedDeletionDoesNotChangeTheResult() = runTest {
      storage.deleteResult = Result.failure(IllegalStateException("delete failed"))

      val result = save(ada, isNew = true)

      assertTrue(result.isSuccess)
      assertEquals(1, people.created.size)
   }

   @Test fun cancellationPropagatesWithoutFurtherSteps() = runTest {
      val cancelled = CancellationException("cancelled")
      val cancellingImages = object : IImageRepository {
         override suspend fun upload(imagePath: String): Result<String> = throw cancelled
      }
      val cancellingSave = PersonUcSave(
         _personRepository = people,
         _imageRepository = cancellingImages,
         _imageFileStorage = storage,
      )

      try {
         cancellingSave(ada, isNew = true)
         fail("Cancellation must propagate")
      }
      catch (exception: CancellationException) {
         assertSame(cancelled, exception)
      }
      assertTrue(people.created.isEmpty())
      assertTrue(storage.deletedPaths.isEmpty())
   }
}
