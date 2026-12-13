package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Reloads the current entity by id, then deletes it through the repository.
 * Only a remaining local path is cleaned up here; server images belong to the API.
 * Ordinary cleanup errors are logged after deletion; cancellation still propagates.
 */
class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()

            // Remote URLs belong to the server; only clean up local files.
            if (person.imagePath.isLocalImagePath()) {
               // Ordinary cleanup failures are logged; cancellation still propagates.
               try {
                  _imageFileStorage.deleteImageFromAppStorage(person.imagePath)
                     .onFailure { throwable ->
                        if (throwable is CancellationException) throw throwable
                        Alog.e(TAG, "delete local person image failed: ${throwable.message}")
                     }
               } catch (e: CancellationException) {
                  throw e
               } catch (e: Exception) {
                  Alog.e(TAG, "delete local person image failed: ${e.message}")
               }
            }
            Unit
         },
         onFinally = {}
      )

   companion object {
      private const val TAG = "<-PersonUcDelete"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - PeopleImagesApi besitzt persistierte Bilder und entfernt sie zusammen mit
 *   der Person. Android darf eine zurückgegebene HTTP(S)-URL nicht lokal löschen.
 *
 * - Nur falls eine Person ausnahmsweise noch auf eine lokale temporäre Datei
 *   verweist, wird diese nach erfolgreicher Serverlöschung bestmöglich bereinigt.
 *
 * Lernziele:
 *
 * - Verantwortungsgrenzen zwischen Client und Server erkennen.
 * - Ressourcen nur über den jeweils zuständigen Speichermechanismus löschen.
 * - Serverfehler von nachgelagertem lokalem Aufräumen unterscheiden.
 */
