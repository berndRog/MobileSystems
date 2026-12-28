package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.remote.ICarWebservice
import de.rogallab.mobile.data.remote.dtos.CarListItemDto
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.testing.FakeCarWebservice
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class CarReadModelTest {
   private val _requests = mutableListOf<String>()
   private var _failure: HttpException? = null
   private val _webservice = object : ICarWebservice by FakeCarWebservice() {
      override suspend fun getListItems(): List<CarListItemDto> {
         _requests += "cars/list-items"
         _failure?.let { throw it }
         return listOf(
            CarListItemDto("c1", "Fiat 500", "https://example.test/500.jpg", 15000, "Ada Lovelace"),
            CarListItemDto("c2", "VW Golf"),
         )
      }

      override suspend fun getAll() = error("Unexpected cars request")
   }
   private val _readModel = CarReadModel(_webservice, NetworkExceptionMapper())

   @Test fun listUsesOneRequestAndPreservesMissingFields() = runTest {
      assertEquals(listOf(
         CarListItem("c1", "Fiat 500", "https://example.test/500.jpg", 15000, "Ada Lovelace"),
         CarListItem("c2", "VW Golf", null, null, null),
      ), _readModel.selectListItems().getOrThrow())
      assertEquals(listOf("cars/list-items"), _requests)
   }

   @Test fun httpFailureIsMappedWithoutAnotherRequest() = runTest {
      _failure = HttpException(Response.error<Unit>(503, "".toResponseBody()))
      val error = _readModel.selectListItems().exceptionOrNull() as HttpRequestException
      assertEquals(503, error.code)
      assertEquals(listOf("cars/list-items"), _requests)
   }
}
