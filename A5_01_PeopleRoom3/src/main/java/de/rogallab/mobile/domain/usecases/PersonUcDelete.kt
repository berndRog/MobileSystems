package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Reloads the current person by id, deletes its row, then attempts image cleanup.
 * Missing rows fail the operation. Ordinary cleanup failures are logged without
 * reversing a completed row deletion; coroutine cancellation still propagates.
 */
class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   // Deletes the database entry before removing its image file.
   // This order prevents a failed repository call from leaving a broken image reference.
   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            // Use the current image path rather than a possibly stale list projection.
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()

            // Ordinary cleanup failures must not hide a successful row deletion.
            // Cancellation remains control flow even after persistence has completed.
            try {
               _imageFileStorage.deleteImageFromAppStorage(person.imagePath)
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     Alog.e(TAG, "delete person image failed: ${throwable.message}")
                  }
            } catch (e: CancellationException) {
               throw e
            } catch (e: Exception) {
               Alog.e(TAG, "delete person image failed: ${e.message}")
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
 * Der Use Case koordiniert fachliches Löschen und technische Bildbereinigung.
 * Die ID wird vor dem Löschen zur aktuellen Domain-Entität aufgelöst.
 * Erst nach erfolgreichem Repository-Zugriff darf die Bilddatei entfernt werden.
 * Best-Effort-Cleanup bedeutet hier: gewöhnliche Dateifehler werden protokolliert,
 * Cancellation wird trotzdem weitergegeben. Datenbank und Dateisystem bilden
 * keine gemeinsame atomare Transaktion.
 */
