package de.rogallab.mobile.validation.data.remote

import android.app.Application
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.testing.FakeImageFileStorage
import de.rogallab.mobile.testing.FakeImageRepository
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.FakePersonWebservice
import java.net.ConnectException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Seed uses R.drawable ids. Robolectric provides the resources.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SeedApiTest {
   private val web = FakePersonWebservice()
   private val people = FakePersonRepository()
   private val images = FakeImageRepository()
   private val storage = FakeImageFileStorage()

   private fun seedApi(webservice: IPersonWebservice = web) = SeedApi(
      _personWeb = webservice,
      _seed = Seed(_imageFileStorage = storage),
      _personUcSave = PersonUcSave(
         _personRepository = people,
         _imageRepository = images,
         _imageFileStorage = storage,
      ),
   )

   @Test fun existingPeoplePreventSeeding() = runTest {
      web.people += FakePersonWebservice.personDto()

      seedApi().seedPeople()

      assertTrue(people.created.isEmpty())
      assertTrue(images.uploaded.isEmpty())
   }

   @Test fun stopsAtTheFirstFailure() = runTest {
      people.createResult = Result.failure(IllegalStateException("write failed"))

      seedApi().seedPeople()

      // The first person fails. No further upload follows.
      assertEquals(1, images.uploaded.size)
      assertTrue(people.created.isEmpty())
   }

   @Test fun unreachableServerEndsWithoutAThrownException() = runTest {
      val offline = object : IPersonWebservice by web {
         override suspend fun countAll(): Int = throw ConnectException("offline")
      }

      // The call returns normally. A thrown exception would fail the test.
      seedApi(offline).seedPeople()

      assertTrue(images.uploaded.isEmpty())
   }
}
