package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Ruft die Person über ihre ID ab.
               val person = _webservice.getById(id).toPerson()
               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 bedeutet, dass es zur ID keinen Datensatz gibt.
               // Das Repository meldet in diesem Fall Result.success(null).
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   // imagePath enthält bereits die URL des Servers oder null.
   // Der Use Case hat ein lokales Bild vorher hochgeladen.
   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.create(person.toPersonDto())
            Alog.d(TAG, "create: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            _webservice.update(
               id = person.id,
               person = person.toPersonDto(),
            )
            Alog.d(TAG, "update: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(
         block = {
            // Bei Response<Unit> wertet das Repository
            // den HTTP-Status selbst aus.
            val response = _webservice.delete(id)
            if (!response.isSuccessful)
               throw HttpException(response)
            Alog.d(TAG, "remove: $id")
         },
         mapException = _networkExceptionMapper::map,
      )

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository führt Einzelabrufe und REST-Schreiboperationen aus.
 * Jede Operation sendet genau einen Request. Bild-Upload und Person-Request
 * koordiniert PersonUcSave. Die Personenliste lädt das ViewModel nach einem
 * expliziten Listen-Read. HTTP 404 ergibt beim Einzelabruf null.
 * resultOf reicht Cancellation weiter.
 */
