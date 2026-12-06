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

/**
 * Coordinates JSON and image requests.
 *
 * Successful server operations update the shared PersonSnapshotStore.
 * PersonReadModel observes the same snapshot and derives projections.
 *
 * Person and image requests are separate operations,
 * so partial server changes can occur.
 */
class PersonRepository(
   private val _webservice: IPersonWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
   private val _snapshotStore: PersonSnapshotStore,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(
         block = {
            try {
               // Load a single person from the server.
               val person = _webservice.getById(id).toPerson()

               // Synchronize the shared snapshot.
               _snapshotStore.upsert(person)

               Alog.d(TAG, "findById: $person")
               person
            }
            catch (exception: HttpException) {
               // HTTP 404 represents the valid result
               // "person does not exist".
               if (exception.code() == 404) null
               else throw exception
            }
         },
         mapException = _networkExceptionMapper::map
      )

   override suspend fun create(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Validate and build a possible file part
            // before creating the resource.
            val imagePart = person.imagePath
               ?.takeUnless(String::isBlank)
               ?.takeUnless(String::isRemoteImageUrl)
               ?.toImageRequestPart()

            // ImageUrl is managed by the server and is therefore
            // not part of the JSON create operation.
            val created = _webservice
               .create(person.copy(imagePath = null).toPersonDto())
               .toPerson()

            // Upload the image if a local image file is available.
            val persisted = try {
               if (imagePart == null) created
               else _webservice
                  .uploadImage(created.id, imagePart)
                  .toPerson()
            }
            catch (t: Throwable) {
               // Attempt to remove the newly created person
               // if the image request fails or is cancelled.
               withContext(NonCancellable) { rollbackCreate(created.id) }
               throw t
            }

            // Publish the completed server result.
            _snapshotStore.upsert(persisted)

            Alog.d(TAG, "create: $persisted")
         },
         mapException = _networkExceptionMapper::map
      )

   override suspend fun update(person: Person): Result<Unit> =
      resultOf(
         block = {
            // Update the person properties.
            // The current ImageUrl is preserved by the server.
            val jsonUpdated = _webservice.update(
               id = person.id,
               person = person.copy(imagePath = null).toPersonDto(),
            ).toPerson()

            // Determine whether the image must be deleted,
            // retained or replaced.
            val imagePath = person.imagePath
               ?.takeUnless(String::isBlank)

            val updated = when {

               // No image: delete the existing server image.
               imagePath == null ->
                  _webservice.deleteImage(person.id)
                     .toPerson()

               // Remote image URL: retain the existing server image.
               imagePath.isRemoteImageUrl() ->
                  jsonUpdated

               // Local image file: upload the replacement image.
               else ->
                  _webservice
                     .uploadImage(person.id, imagePath.toImageRequestPart())
                     .toPerson()
            }

            // Publish the completed server result.
            _snapshotStore.upsert(updated)

            Alog.d(TAG, "update: $updated")
            Unit
         },
         mapException = _networkExceptionMapper::map
      )

   override suspend fun remove(person: Person): Result<Unit> =
      resultOf(
         block = {

            // Delete the person from the server.
            val response = _webservice.delete(person.id)

            if (!response.isSuccessful)
               throw HttpException(response)

            // Remove the person from the shared snapshot.
            _snapshotStore.remove(person.id)

            Alog.d(TAG, "remove: $person")
            Unit
         },
         mapException = _networkExceptionMapper::map
      )

   // POST Person and POST Image are independent HTTP operations.
   // If the image request fails, attempt to delete the newly
   // created person before retrying.
   //
   // This is a best-effort compensation. Cancellation or a
   // failing DELETE can leave the server resource in place.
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
 * REST-basierte Persistenz
 *
 * Das PersonRepository implementiert die CRUD-Operationen.
 * Personendaten werden als JSON übertragen, lokale Bilder
 * als separate Multipart-Requests.
 *
 * Die Antwort des letzten erfolgreichen Verarbeitungsschritts
 * liefert die maßgeblichen Personendaten einschließlich
 * der serverseitigen ImageUrl.
 *
 * Reaktive Pipeline
 *
 * Retrofit stellt im Gegensatz zu Room keine beobachtbare
 * Datenquelle bereit.
 *
 * Der PersonSnapshotStore simuliert eine reaktive Datenquelle
 * durch einen gemeinsamen StateFlow.
 *
 * Das Repository aktualisiert nach erfolgreichen HTTP-Requests
 * den gemeinsamen Personenbestand:
 *
 *    findById() -> snapshotStore.upsert()
 *    create()   -> snapshotStore.upsert()
 *    update()   -> snapshotStore.upsert()
 *    remove()   -> snapshotStore.remove()
 *
 * Das PersonReadModel beobachtet den gemeinsamen StateFlow
 * und erzeugt daraus die benötigten Projektionen.
 *
 * Repository und ReadModel sind voneinander unabhängig,
 * verwenden jedoch dieselbe Store-Instanz.
 *
 * Konsistenz und Transaktionen
 *
 * Mehrere HTTP-Requests bilden keine gemeinsame Transaktion.
 * Ein gescheiterter Bildrequest kann bereits gespeicherte
 * Personendaten auf dem Server zurücklassen.
 *
 * Create versucht einen kompensierenden DELETE.
 * Update besitzt keinen Rollback.
 * Auch die Kompensation kann scheitern.
 *
 * Erst das vollständig erfolgreiche Ergebnis aktualisiert
 * den gemeinsamen Personenbestand.
 *
 * Einheitliche Fehlerbehandlung
 *
 * resultOf() kapselt die technische Fehlerbehandlung und
 * stellt das Ergebnis als Result<T> bereit.
 *
 * NetworkExceptionMapper bildet technische Exceptions auf
 * einheitliche NetworkExceptions ab.
 *
 * Coroutine-Cancellation wird weitergeworfen und nicht
 * als fachlicher Fehler behandelt.
 *
 * Explizite try-catch-Blöcke dienen der Behandlung
 * fachlich notwendiger Sonderfälle:
 *
 *    findById()     -> HTTP 404 als gültiges Ergebnis
 *    create()       -> kompensierender DELETE
 *    rollbackCreate -> Fehlerprotokollierung
 *
 * Grenzen der Reaktivität
 *
 * Änderungen anderer REST-Clients werden nicht automatisch
 * erkannt. Die reaktive Pipeline ist auf den lokalen
 * Anwendungsprozess begrenzt.
 *
 * Die Synchronisation des vollständigen Personenbestands
 * erfolgt durch das PersonReadModel.
 */