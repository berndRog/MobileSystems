package de.rogallab.mobile.validation.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import kotlinx.serialization.json.jsonArray
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.di.networkModule
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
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
// A local HTTP server records the requests they send.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class WebserviceContractTest {
   @get:Rule val folder = TemporaryFolder()
   private data class Reply(
      val code: Int,
      val body: String = "",
   )
   private data class Request(
      val method: String,
      val path: String,
      val contentType: String?,
      val body: String,
   )

   private val _replies = LinkedBlockingQueue<Reply>()
   private val _requests = LinkedBlockingQueue<Request>()
   private val _server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

   private fun takeRequest() = requireNotNull(_requests.poll(5, TimeUnit.SECONDS))
   private lateinit var _koin: Koin

   private val _imageUrl = "http://127.0.0.1:5082/usedcarsapi/v1/images/ada.jpg"
   private val _ada = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
   private val _personJson = """{"id":"p1","firstName":"Ada","lastName":"Lovelace"}"""

   @Before fun setUp() {
      _server.createContext("/") { exchange ->
         exchange.use {
            _requests.add(Request(
               method = exchange.requestMethod,
               path = exchange.requestURI.rawPath,
               contentType = exchange.requestHeaders.getFirst("Content-Type"),
               body = exchange.requestBody.readBytes().decodeToString(),
            ))
            val reply = requireNotNull(_replies.poll())
            val body = reply.body.encodeToByteArray()
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.sendResponseHeaders(reply.code, if (body.isEmpty()) -1L else body.size.toLong())
            if (body.isNotEmpty()) exchange.responseBody.write(body)
         }
      }
      _server.start()
      _koin = startKoin {
         androidContext(ApplicationProvider.getApplicationContext())
         modules(
            networkModule(
               baseUrl = "http://127.0.0.1:${_server.address.port}/",
               isDebug = false,
               connectionPolicy = ConnectionPolicy.NONE,
            ),
            appModule(),
         )
      }.koin
   }

   @After fun tearDown() {
      stopKoin()
      _server.stop(0)
   }

   private fun jsonBody(request: Request): JsonObject =
      _koin.get<Json>().parseToJsonElement(request.body).jsonObject

   @Test fun uploadPostsOneFilePartAndReturnsTheUrl() = runTest {
      val image = folder.newFile("ada.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
      _replies.add(Reply(code = 201, body = """{"imageUrl":"$_imageUrl"}"""))

      val result = _koin.get<IImageRepository>().upload(image.path)

      assertEquals(_imageUrl, result.getOrThrow())
      val request = takeRequest()
      assertEquals("POST", request.method)
      assertEquals("/usedcarsapi/v1/images", request.path)
      assertTrue(requireNotNull(request.contentType).startsWith("multipart/form-data"))
      val body = request.body
      assertEquals(1, Regex("Content-Disposition: form-data; name=\"file\"").findAll(body).count())
      assertEquals(1, Regex("Content-Disposition: form-data").findAll(body).count())
   }

   @Test fun createSendsTheImageUrlInTheJson() = runTest {
      _replies.add(Reply(code = 201, body = _personJson))

      _koin.get<IPersonRepository>().create(_ada.copy(imagePath = _imageUrl)).getOrThrow()

      val request = takeRequest()
      assertEquals("POST", request.method)
      assertEquals("/usedcarsapi/v1/people", request.path)
      assertEquals(_imageUrl, jsonBody(request)["imageUrl"]!!.jsonPrimitive.content)
   }

   @Test fun updateWithoutImageSendsNoImageUrlField() = runTest {
      _replies.add(Reply(code = 200, body = _personJson))

      _koin.get<IPersonRepository>().update(_ada.copy(imagePath = null)).getOrThrow()

      val request = takeRequest()
      assertEquals("PUT", request.method)
      assertEquals("/usedcarsapi/v1/people/p1", request.path)
      // Shared Json omits null values.
      // The API reads a missing field as no image.
      assertFalse(jsonBody(request).containsKey("imageUrl"))
   }

   @Test fun findByIdTurnsHttp404IntoSuccessWithNull() = runTest {
      _replies.add(Reply(code = 404))

      val result = _koin.get<IPersonRepository>().findById("missing")

      assertTrue(result.isSuccess)
      assertNull(result.getOrThrow())
      assertEquals("/usedcarsapi/v1/people/missing", takeRequest().path)
   }
   @Test fun sellerCarsUsesThePersonScopedRoute() = runTest {
      _replies.add(Reply(code = 200, body = """[
         {"id":"c1","manufacturer":"Fiat","model":"500","price":15000,"imageUrls":[],"personId":"p1"}
      ]"""))

      val cars = _koin.get<ICarReadModel>().findBySellerId("p1").getOrThrow()

      assertEquals("c1", cars.single().id)
      val request = takeRequest()
      assertEquals("GET", request.method)
      assertEquals("/usedcarsapi/v1/people/p1/cars", request.path)
      assertTrue(_requests.isEmpty())
   }

   @Test fun deleteConflictRemainsHttp409() = runTest {
      _replies.add(Reply(
         code = 409,
         body = """{"status":409,"code":"person.has_relations"}""",
      ))

      val result = _koin.get<IPersonRepository>().remove("p1")

      assertEquals(409, (result.exceptionOrNull() as HttpRequestException).code)
      val request = takeRequest()
      assertEquals("DELETE", request.method)
      assertEquals("/usedcarsapi/v1/people/p1", request.path)
      assertTrue(_requests.isEmpty())
   }
   @Test fun listProjectionsUseTheirOwnRoutesAndKeepServerValues() = runTest {
      _replies.add(Reply(200, """[{"id":"c1","displayName":"Fiat 500","sellerFullName":"Ada Lovelace"}]"""))
      _replies.add(Reply(200, """[{"id":"t1","driverFullName":"Grace Hopper","carDisplayName":"Fiat 500","start":"2026-10-20T15:00:00Z","isCompleted":false}]"""))

      val cars = _koin.get<ICarReadModel>().selectListItems().getOrThrow()
      val drives = _koin.get<ITDriveReadModel>().selectListItems().getOrThrow()

      assertEquals("Ada Lovelace", cars.single().sellerFullName)
      assertNull(cars.single().primaryImagePath)
      assertEquals("Grace Hopper", drives.single().driverFullName)
      assertEquals("Fiat 500", drives.single().carDisplayName)
      assertEquals(kotlin.time.Instant.parse("2026-10-20T15:00:00Z"), drives.single().start)
      assertEquals("/usedcarsapi/v1/cars/list-items", takeRequest().path)
      assertEquals("/usedcarsapi/v1/tdrives/list-items", takeRequest().path)
      assertTrue(_requests.isEmpty())
   }

   @Test fun updateSendsTheEntireOrderedCarImageList() = runTest {
      val urls = listOf("https://example.test/a.jpg", "https://example.test/b.jpg")
      _replies.add(Reply(200, """{"id":"c1","manufacturer":"Fiat","model":"500","imageUrls":[],"personId":"p1"}"""))

      _koin.get<ICarRepository>().update(Car(
         id = "c1", manufacturer = "Fiat", model = "500", imagePaths = urls, personId = "p1",
      )).getOrThrow()

      val request = takeRequest()
      assertEquals("PUT", request.method)
      assertEquals("/usedcarsapi/v1/cars/c1", request.path)
      assertEquals(urls, jsonBody(request).getValue("imageUrls").jsonArray.map { it.jsonPrimitive.content })
      assertTrue(_requests.isEmpty())
   }
}
