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
   private val people = FakePersonRepository()
   private val images = FakeImageRepository()
   private val storage = FakeImageFileStorage()
   private val save = PersonUcSave(
      _personRepository = people,
      _imageRepository = images,
      _imageFileStorage = storage,
   )
   private val ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")

   @Test fun uploadsALocalImageBeforeThePersonRequest() = runTest {
      val result = save(ada.copy(imagePath = "/images/ada.jpg"), isNew = true)

      assertTrue(result.isSuccess)
      assertEquals(listOf("/images/ada.jpg"), images.uploaded)
      // The person request carries the URL returned by the upload.
      assertEquals(FakeImageRepository.IMAGE_URL, people.created.single().imagePath)
   }

   @Test fun sendsNoPersonRequestAfterAFailedUpload() = runTest {
      images.uploadResult = Result.failure(IllegalStateException("upload failed"))

      val result = save(ada.copy(imagePath = "/images/ada.jpg"), isNew = true)

      assertTrue(result.isFailure)
      assertTrue(people.created.isEmpty())
   }

   @Test fun keepsAServerUrlWithoutUpload() = runTest {
      val url = "http://127.0.0.1:5082/usedcarsapi/v1/images/ada.jpg"

      save(ada.copy(imagePath = url), isNew = false).getOrThrow()

      assertTrue(images.uploaded.isEmpty())
      assertEquals(url, people.updated.single().imagePath)
   }

   @Test fun savesAPersonWithoutImageWithoutUpload() = runTest {
      save(ada, isNew = false).getOrThrow()

      assertTrue(images.uploaded.isEmpty())
      assertNull(people.updated.single().imagePath)
   }
}
