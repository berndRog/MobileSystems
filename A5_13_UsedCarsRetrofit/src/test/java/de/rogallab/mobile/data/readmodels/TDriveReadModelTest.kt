package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveListItemDto
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.testing.FakeTDriveWebservice
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import kotlin.time.Instant

class TDriveReadModelTest {
   private val _start = Instant.parse("2026-10-20T15:00:00Z")
   private var _requests = 0
   private var _failure: HttpException? = null
   private val _webservice = object : ITDriveWebservice by FakeTDriveWebservice() {
      override suspend fun getListItems(): List<TDriveListItemDto> {
         _requests++
         _failure?.let { throw it }
         return listOf(TDriveListItemDto("t1", "Ada Lovelace", "Fiat 500", _start, false))
      }

      override suspend fun getAll() = error("Unexpected tdrives request")
   }
   private val _readModel = TDriveReadModel(_webservice, NetworkExceptionMapper())

   @Test fun listMapsTheServerProjectionWithOneRequest() = runTest {
      assertEquals(listOf(TDriveListItem("t1", "Ada Lovelace", "Fiat 500", _start, false)),
         _readModel.selectListItems().getOrThrow())
      assertEquals(1, _requests)
   }

   @Test fun httpFailureIsMappedWithoutAnotherRequest() = runTest {
      _failure = HttpException(Response.error<Unit>(503, "".toResponseBody()))
      assertEquals(503, (_readModel.selectListItems().exceptionOrNull() as HttpRequestException).code)
      assertEquals(1, _requests)
   }
}
