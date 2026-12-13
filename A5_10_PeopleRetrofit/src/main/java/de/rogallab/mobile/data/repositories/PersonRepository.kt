package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.isRemoteImageUrl
import de.rogallab.mobile.data.remote.toImageRequestPart
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.HttpException

// JSON- und Bild-Requests koordinieren, ohne fachliche Datenbestände zu halten.
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Eine einzelne Person vom Server laden.
               val person = _webservice.getById(id).toPerson()

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 entspricht dem gültigen Ergebnis
               // „Person nicht vorhanden“.
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Einen möglichen Dateiteil validieren und erstellen,
            // bevor die Ressource angelegt wird.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // ImageUrl wird vom Server verwaltet und ist deshalb
            // kein Bestandteil der JSON-Create-Operation.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // Das Bild hochladen, sofern eine lokale Bilddatei vorhanden ist.
            val persisted = try {
               if (imagePart == null) created
               else _webservice
                  .uploadImage(created.id, imagePart)
                  .toPerson()
            }
            catch (t: Throwable) {
               // Versuchen, die neu angelegte Person zu entfernen,
               // wenn der Bild-Request fehlschlägt oder abgebrochen wird.
               withContext(NonCancellable) { rollbackCreate(created.id) }
               throw t
            }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Die Person-Eigenschaften aktualisieren.
            // Der Server erhält die aktuelle ImageUrl.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // Ermitteln, ob das Bild gelöscht werden muss,
            // erhalten oder ersetzt.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // Kein Bild: Das vorhandene Serverbild löschen.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Remote-Bild-URL: Das vorhandene Serverbild erhalten.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Lokale Bilddatei: Das Ersatzbild hochladen.
               else ->
                  _webservice
                     .uploadImage(person.id, imagePath.toImageRequestPart())
                     .toPerson()
            }

            Alog.d(TAG, "update: $updated")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {

            // Die Person vom Server löschen.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST Person und POST Image sind unabhängige HTTP-Operationen.
   // Schlägt der Bild-Request fehl, versuchen, die neu
   // angelegte Person vor einem Retry.
   //
   // Dies ist eine Best-Effort-Kompensation. Cancellation oder ein
   // fehlgeschlagenes DELETE können die Serverressource zurücklassen.
   private suspend fun rollbackCreate(id: String) {
      try {
         val response = _webservice.delete(id)

         if (!response.isSuccessful)
            Alog.e(TAG, "rollback create failed: HTTP ${response.code()}")
      }
      catch (throwable: Throwable) {
         Alog.e(TAG, "rollback create failed: ${throwable.message}")
      }
   }

   companion object {
      private const val TAG = "<-PersonRepository"
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das Repository führt Einzelabrufe und REST-Schreiboperationen aus.
 * Es hält keinen fachlichen Listenbestand. Änderungen werden durch einen
 * expliziten Listen-Read im ViewModel sichtbar.
 * JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Die bestehende Kompensation einschließlich NonCancellable bleibt erhalten.
 * Fehlerklassifikation, HTTP-404-Vertrag und Cancellation bleiben unverändert.
 */
