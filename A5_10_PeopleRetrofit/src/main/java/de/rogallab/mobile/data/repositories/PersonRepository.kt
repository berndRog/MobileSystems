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

// Koordiniert JSON- und Bild-Requests für einzelne Personen.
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

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Eine lokale Datei vorab prüfen.
            //    So scheitert ein ungültiger Pfad vor dem POST.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // 2. Die Person über JSON anlegen. Der Server verwaltet imageUrl.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // 3. Der Upload verwendet die ID aus der Antwort
            //    auf den Create-Request.
            val persisted =
               try {
                  if (imagePart == null) created
                  else _webservice
                     .uploadImage(created.id, imagePart)
                     .toPerson()
               }
               catch (throwable: Throwable) {
                  // Scheitert der Upload oder wird er abgebrochen, versucht
                  // das Repository, die zuvor angelegte Person wieder zu löschen.
                  withContext(NonCancellable) { rollbackCreate(created.id) }
                  throw throwable
               }

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // 1. Die Personendaten über JSON aktualisieren.
            // Der Server behält beim JSON-Update die vorhandene imageUrl.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // 2. Der Bildpfad entscheidet, ob die Bildressource gelöscht,
            // beibehalten oder durch einen Upload ersetzt wird.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // Ein fehlender Pfad fordert die Löschung des Serverbilds an.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Bei einer HTTP(S)-URL bleibt das Serverbild unverändert.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Eine lokale Datei wird als Ersatzbild hochgeladen.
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

            // Bei Response<Unit> wertet das Repository
            // den HTTP-Status selbst aus.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            Alog.d(TAG, "remove: $person")
         },
         mapException = _networkExceptionMapper::map,
      )

   // POST für die Person und POST für das Bild sind getrennte HTTP-Operationen.
   // Bei einem fehlgeschlagenen Bild-Request versucht das Repository,
   // die neu angelegte Person zu löschen.
   //
   // NonCancellable ermöglicht den Löschversuch
   // auch nach einem Coroutine-Abbruch.
   // Scheitert DELETE, kann der Datensatz auf dem Server verbleiben.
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
 * Die Personenliste wird nach einem expliziten Listen-Read im ViewModel
 * aktualisiert. JSON und Bildübertragung bleiben getrennte HTTP-Operationen.
 * Bei Create läuft der Löschversuch in NonCancellable. Bei Update kann
 * das JSON-Update trotz nachfolgendem Bildfehler bestehen bleiben.
 * HTTP 404 ergibt beim Einzelabruf null. resultOf reicht Cancellation weiter.
 */
