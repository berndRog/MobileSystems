package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveDto
import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.StartInPastException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.testing.FakeTDriveWebservice
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import kotlin.time.Instant

class TDriveRepositoryTest {
   private val _start = Instant.parse("2026-10-20T15:10:00Z")
   private val _drive = TDrive("t1", "p1", "c1", _start, false)
   private val _requests = mutableListOf<String>()

   private fun repository(
      body: String,
      status: Int = 409,
   ): TDriveRepository {
      val webservice = object : ITDriveWebservice by FakeTDriveWebservice() {
         override suspend fun create(tDrive: TDriveDto): TDriveDto {
            _requests += "POST"
            throw HttpException(Response.error<Unit>(status, body.toResponseBody()))
         }

         override suspend fun update(
            id: String,
            tDrive: TDriveDto,
         ): TDriveDto {
            _requests += "PUT $id"
            throw HttpException(Response.error<Unit>(status, body.toResponseBody()))
         }
      }
      return TDriveRepository(webservice, NetworkExceptionMapper(), Json { ignoreUnknownKeys = true })
   }

   @Test fun bookingConflictReturnsTheFreeInstantOnCreateAndUpdate() = runTest {
      val repository = repository("""{"status":409,"code":"tdrive.car_booked","freeFrom":"2026-10-20T15:31:00Z"}""")
      val create = repository.create(_drive).exceptionOrNull() as CarAlreadyBookedException
      val update = repository.update(_drive).exceptionOrNull() as CarAlreadyBookedException
      assertEquals(Instant.parse("2026-10-20T15:31:00Z"), create.freeFrom)
      assertEquals(create.freeFrom, update.freeFrom)
      assertEquals(listOf("POST", "PUT t1"), _requests)
   }

   @Test fun otherConflictCodesRemainAnHttpError() = runTest {
      val repository = repository("""{"code":"tdrive.id_exists","freeFrom":"2026-10-20T15:31:00Z"}""")
      val failure = repository.create(_drive).exceptionOrNull() as HttpRequestException
      assertEquals(409, failure.code)
   }

   @Test fun unreadableOrIncompleteConflictRemainsAnHttpError() = runTest {
      for (body in listOf("invalid json", """{"code":"tdrive.car_booked","freeFrom":"invalid"}""",
         """{"code":"tdrive.car_booked"}""")) {
         val failure = repository(body).update(_drive).exceptionOrNull() as HttpRequestException
         assertEquals(409, failure.code)
      }
   }

   @Test fun startInPastIsRecognisedOnCreateAndUpdate() = runTest {
      val repository = repository(
         body = """{"status":400,"title":"Bad Request","code":"tdrive.start_in_past"}""",
         status = 400,
      )
      assertTrue(repository.create(_drive).exceptionOrNull() is StartInPastException)
      assertTrue(repository.update(_drive).exceptionOrNull() is StartInPastException)
      assertEquals(listOf("POST", "PUT t1"), _requests)
   }

   @Test fun otherOrUnreadableBadRequestRemainsAnHttpError() = runTest {
      for (body in listOf("""{"code":"tdrive.car_not_found"}""", "invalid json", "")) {
         val failure = repository(body = body, status = 400)
            .create(_drive).exceptionOrNull() as HttpRequestException
         assertEquals(400, failure.code)
      }
   }

   @Test fun bookingCodeWithADifferentStatusRemainsAnHttpError() = runTest {
      val repository = repository(
         body = """{"code":"tdrive.car_booked","freeFrom":"2026-10-20T15:31:00Z"}""",
         status = 400,
      )
      val failure = repository.update(_drive).exceptionOrNull() as HttpRequestException
      assertEquals(400, failure.code)
   }
}
