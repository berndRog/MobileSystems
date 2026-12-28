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
   private val _web = FakePersonWebservice()
   private val _people = FakePersonRepository()
   private val _images = FakeImageRepository()
   private val _storage = FakeImageFileStorage()

   private fun seedApi(webservice: IPersonWebservice = _web) = SeedApi(
      _personWeb = webservice,
      _seed = Seed(_imageFileStorage = _storage),
      _personUcSave = PersonUcSave(
         _personRepository = _people,
         _imageRepository = _images,
         _imageFileStorage = _storage,
      ),
   )

   @Test fun existingPeoplePreventSeeding() = runTest {
      _web.people += FakePersonWebservice.personDto()

      seedApi().seedPeople()

      assertTrue(_people.created.isEmpty())
      assertTrue(_images.uploaded.isEmpty())
   }

   @Test fun stopsAtTheFirstFailure() = runTest {
      _people.createResult = Result.failure(IllegalStateException("write failed"))

      seedApi().seedPeople()

      // The first person fails. No further upload follows.
      assertEquals(1, _images.uploaded.size)
      assertTrue(_people.created.isEmpty())
   }

   @Test fun unreachableServerEndsWithoutAThrownException() = runTest {
      val offline = object : IPersonWebservice by _web {
         override suspend fun countAll(): Int = throw ConnectException("offline")
      }

      // The call returns normally. A thrown exception would fail the test.
      seedApi(offline).seedPeople()

      assertTrue(_images.uploaded.isEmpty())
   }
}
