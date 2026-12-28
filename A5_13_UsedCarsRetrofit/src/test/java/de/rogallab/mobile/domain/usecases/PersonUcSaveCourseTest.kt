package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.testing.FakeImageFileStorage
import de.rogallab.mobile.testing.FakeImageRepository
import de.rogallab.mobile.testing.FakePersonRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonUcSaveCourseTest {
   private val _people = FakePersonRepository()
   private val _images = FakeImageRepository()
   private val _storage = FakeImageFileStorage()
   private val _save = PersonUcSave(
      _personRepository = _people,
      _imageRepository = _images,
      _imageFileStorage = _storage,
   )
   private val _ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")

   @Test fun uploadsALocalImageBeforeThePersonRequest() = runTest {
      val result = _save(_ada.copy(imagePath = "/images/ada.jpg"), isNew = true)

      assertTrue(result.isSuccess)
      assertEquals(listOf("/images/ada.jpg"), _images.uploaded)
      // The person request carries the URL returned by the upload.
      assertEquals(FakeImageRepository.IMAGE_URL, _people.created.single().imagePath)
   }

   @Test fun sendsNoPersonRequestAfterAFailedUpload() = runTest {
      _images.uploadResult = Result.failure(IllegalStateException("upload failed"))

      val result = _save(_ada.copy(imagePath = "/images/ada.jpg"), isNew = true)

      assertTrue(result.isFailure)
      assertTrue(_people.created.isEmpty())
   }

   @Test fun keepsAServerUrlWithoutUpload() = runTest {
      val url = "http://127.0.0.1:5082/usedcarsapi/v1/images/ada.jpg"

      _save(_ada.copy(imagePath = url), isNew = false).getOrThrow()

      assertTrue(_images.uploaded.isEmpty())
      assertEquals(url, _people.updated.single().imagePath)
   }

   @Test fun savesAPersonWithoutImageWithoutUpload() = runTest {
      _save(_ada, isNew = false).getOrThrow()

      assertTrue(_images.uploaded.isEmpty())
      assertNull(_people.updated.single().imagePath)
   }
}
