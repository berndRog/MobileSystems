package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toTestDrive
import de.rogallab.mobile.data.mapping.toTestDriveDto
import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveConflictDto
import de.rogallab.mobile.domain.CarAlreadyBookedException
import kotlinx.serialization.json.Json
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class TDriveRepository(
   private val _webservice: ITDriveWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
   private val _json: Json,
) : ITDriveRepository {


   override suspend fun findById(id: String): Result<TDrive?> =
      resultOf(
         block = {
            try {
               val tDrive = _webservice.getById(id).toTestDrive()
               Alog.d(TAG, "findById: $tDrive")
               tDrive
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

   override suspend fun create(tDrive: TDrive): Result<Unit> =
      save { _webservice.create(tDrive.toTestDriveDto()) }

   override suspend fun update(tDrive: TDrive): Result<Unit> =
      save { _webservice.update(id = tDrive.id, tDrive = tDrive.toTestDriveDto()) }

   private suspend fun save(write: suspend () -> Unit): Result<Unit> =
      resultOf(
         block = {
            try {
               write()
            }
            catch (exception: HttpException) {
               if (exception.code() == 409) {
                  // Nur die Servermeldung zur Buchung enthält die freie Startzeit.
                  val conflict = resultOf(block = {
                     exception.response()?.errorBody()?.use { body ->
                        _json.decodeFromString<TDriveConflictDto>(body.string())
                     }
                  }).getOrNull()
                  if (conflict?.code == "tdrive.car_booked") {
                     throw CarAlreadyBookedException(conflict.freeFrom)
                  }
               }
               throw exception
            }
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
      private const val TAG = "<-TDriveRepository"
   }
}
