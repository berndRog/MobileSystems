package de.rogallab.mobile.validation.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.di.networkModule
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The repositories use the Retrofit and Json setup from Shared.
// MockWebServer records the HTTP requests they send.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class WebserviceContractTest {
   @get:Rule val folder = TemporaryFolder()
   private val _server = MockWebServer()
   private lateinit var _koin: Koin

   private val _imageUrl = "http://127.0.0.1:5081/peopleapi/v1/images/ada.jpg"
   private val _ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
   private val _personJson = """{"id":"p1","firstName":"Ada","lastName":"Lovelace"}"""

   @Before fun setUp() {
      _server.start()
      _koin = startKoin {
         androidContext(ApplicationProvider.getApplicationContext())
         modules(
            networkModule(
               baseUrl = _server.url("/").toString(),
               isDebug = false,
               connectionPolicy = ConnectionPolicy.NONE,
            ),
            appModule(),
         )
      }.koin
   }

   @After fun tearDown() {
      stopKoin()
      _server.close()
   }

   private fun jsonBody(request: RecordedRequest): JsonObject =
      _koin.get<Json>().parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject

   @Test fun uploadPostsOneFilePartAndReturnsTheUrl() = runTest {
      val image = folder.newFile("ada.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
      _server.enqueue(MockResponse(code = 201, body = """{"imageUrl":"$_imageUrl"}"""))

      val result = _koin.get<IImageRepository>().upload(image.path)

      assertEquals(_imageUrl, result.getOrThrow())
      val request = _server.takeRequest()
      assertEquals("POST", request.method)
      assertEquals("/peopleapi/v1/images", request.url.encodedPath)
      assertTrue(request.headers["Content-Type"]!!.startsWith("multipart/form-data"))
      val body = requireNotNull(request.body).utf8()
      assertEquals(1, Regex("Content-Disposition: form-data; name=\"file\"").findAll(body).count())
      assertEquals(1, Regex("Content-Disposition: form-data").findAll(body).count())
   }

   @Test fun createSendsTheImageUrlInTheJson() = runTest {
      _server.enqueue(MockResponse(code = 201, body = _personJson))

      _koin.get<IPersonRepository>().create(_ada.copy(imagePath = _imageUrl)).getOrThrow()

      val request = _server.takeRequest()
      assertEquals("POST", request.method)
      assertEquals("/peopleapi/v1/people", request.url.encodedPath)
      assertEquals(_imageUrl, jsonBody(request)["imageUrl"]!!.jsonPrimitive.content)
   }

   @Test fun updateWithoutImageSendsNoImageUrlField() = runTest {
      _server.enqueue(MockResponse(code = 200, body = _personJson))

      _koin.get<IPersonRepository>().update(_ada.copy(imagePath = null)).getOrThrow()

      val request = _server.takeRequest()
      assertEquals("PUT", request.method)
      assertEquals("/peopleapi/v1/people/p1", request.url.encodedPath)
      // Shared Json omits null values.
      // The API reads a missing field as no image.
      assertFalse(jsonBody(request).containsKey("imageUrl"))
   }

   @Test fun findByIdTurnsHttp404IntoSuccessWithNull() = runTest {
      _server.enqueue(MockResponse(code = 404))

      val result = _koin.get<IPersonRepository>().findById("missing")

      assertTrue(result.isSuccess)
      assertNull(result.getOrThrow())
      assertEquals("/peopleapi/v1/people/missing", _server.takeRequest().url.encodedPath)
   }
}
