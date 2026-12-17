package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toCar
import de.rogallab.mobile.data.mapping.toCarDto
import de.rogallab.mobile.data.remote.ICarWebservice
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class CarRepository(
   private val _webservice: ICarWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : ICarRepository {

   fun observeAll() = flow {
      emit(resultOf(
         block = { _webservice.getAll().map { it.toCar() } },
         mapException = _networkExceptionMapper::map,
      ))
   }

   suspend fun findBySellerId(sellerId: String): Result<List<Car>> =
      resultOf(
         block = { _webservice.getByPersonId(sellerId).map { it.toCar() } },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun findById(id: String): Result<Car?> =
      resultOf(
         block = {
            try {
               val car = _webservice.getById(id).toCar()
               Alog.d(TAG, "findById: $car")
               car
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet: Der Server kennt diese ID nicht. Das ist
               // hier kein Fehler.
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(car: Car): Result<Unit> =
      resultOf(
         block = {
            _webservice.create(car.toCarDto())
            Alog.d(TAG, "create: $car")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(car: Car): Result<Unit> =
      resultOf(
         block = {
            _webservice.update(
               id = car.id,
               car = car.toCarDto(),
            )
            Alog.d(TAG, "update: $car")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(
         block = {
            // Response<Unit> wirft bei einem HTTP-Fehler keine Exception.
            val response = _webservice.delete(id)
            if (!response.isSuccessful)
               throw HttpException(response)
            Alog.d(TAG, "remove: $id")
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-CarRepository"
   }
}
