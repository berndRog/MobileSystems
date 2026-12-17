package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException

// Jede Operation sendet genau einen Request.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   fun observeAll() = flow {
      emit(resultOf(
         block = { _webservice.getAll().map { it.toPerson() } },
         mapException = _networkExceptionMapper::map,
      ))
   }

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               val person = _webservice.getById(id).toPerson()
               Alog.d(TAG, "findById: $person")
               person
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
            // Response<Unit> wirft bei einem HTTP-Fehler keine Exception.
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
 * Didaktik
 * Das Repository ist die Grenze zwischen Domain und HTTP. Nach außen arbeitet
 * es mit Person, nach innen mit PersonDto. Das ViewModel deutet HTTP 409
 * beim Löschen als fachlichen Konflikt.
 *
 * An dieser Grenze wird aus einer Exception ein Result. resultOf übernimmt die
 * Umwandlung. Der NetworkExceptionMapper ordnet technische Fehler ein, zum
 * Beispiel Timeout oder HTTP 500. Die UI kann dazu passende Texte zeigen.
 *
 * Nicht jeder HTTP-Fehler ist ein Fehler der App. HTTP 404 beim Laden heißt nur,
 * dass es die Person nicht gibt. Das Repository meldet dafür success mit null,
 * so wie das Repository in A5_01.
 *
 * Lernziele
 * - Sie können Fehler an der Grenze zu HTTP in ein Result umwandeln.
 * - Sie können HTTP-Status fachlich deuten.
 * - Sie können die Repositories von A5_01 und A5_10 vergleichen.
 */
