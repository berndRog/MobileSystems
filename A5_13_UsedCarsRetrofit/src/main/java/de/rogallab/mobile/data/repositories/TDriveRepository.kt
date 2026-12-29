package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toTDrive
import de.rogallab.mobile.data.mapping.toTDriveDto
import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveErrorDto
import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.StartInPastException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.serialization.json.Json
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
               val tDrive = _webservice.getById(id).toTDrive()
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
      save { _webservice.create(tDrive.toTDriveDto()) }

   override suspend fun update(tDrive: TDrive): Result<Unit> =
      save { _webservice.update(id = tDrive.id, tDrive = tDrive.toTDriveDto()) }

   private suspend fun save(write: suspend () -> Unit): Result<Unit> =
      resultOf(
         block = {
            try {
               write()
            }
            catch (exception: HttpException) {
               // Der Status allein genügt nicht. HTTP 409 kann auch eine
               // doppelte ID bedeuten. Erst der code nennt den Grund.
               when (exception.code()) {
                  400 -> if (readError(exception)?.code == "tdrive.start_in_past") {
                     throw StartInPastException()
                  }
                  409 -> {
                     val error = readError(exception)
                     if (error?.code == "tdrive.car_booked" && error.freeFrom != null) {
                        throw CarAlreadyBookedException(error.freeFrom)
                     }
                  }
               }
               throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   // Ist der Inhalt nicht lesbar, bleibt es ein normaler Fehler.
   private suspend fun readError(exception: HttpException): TDriveErrorDto? =
      resultOf(block = { exception.response()?.errorBody()?.use { _json.decodeFromString<TDriveErrorDto>(it.string()) } })
         .getOrNull()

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

/*
 * Didaktik
 * Die Regel mit den 30 Minuten prüft nur der Server. Er sieht alle Buchungen,
 * auch die anderer Geräte. Die App würde nur ihren eigenen Stand kennen.
 *
 * Lehnt der Server ab, antwortet er mit HTTP 409 und ProblemDetails. Das Feld
 * code nennt den Grund, freeFrom die nächste freie Zeit. Das Repository macht
 * daraus eine CarAlreadyBookedException. Das ViewModel zeigt sie wie in
 * A5_02 an.
 *
 * Auch den Beginn in der Zukunft prüft nur der Server. Seine Uhr gilt für
 * alle Geräte. Er antwortet mit HTTP 400 und einem eigenen code. Daraus wird
 * eine StartInPastException.
 *
 * Jeder andere Fehler läuft wie gewohnt über den NetworkExceptionMapper.
 *
 * Lernziele
 * - Sie können eine fachliche Ablehnung des Servers erkennen.
 * - Sie können eine Fehlerantwort in eine Exception der Domain übersetzen.
 */
