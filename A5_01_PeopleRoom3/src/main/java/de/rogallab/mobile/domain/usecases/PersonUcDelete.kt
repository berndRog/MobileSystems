package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Aktuelle Person anhand ihrer ID erneut laden, die Zeile löschen und danach Bild-Cleanup versuchen.
 * Fehlende Zeilen führen zum Fehler. Übliche Cleanup-Fehler werden protokolliert, ohne
 * eine abgeschlossene Zeilenlöschung rückgängig zu machen; Coroutine-Cancellation wird weiterhin weitergegeben.
 */
class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   // Datenbankeintrag vor der Bilddatei entfernen.
   // Diese Reihenfolge verhindert eine defekte Bildreferenz bei fehlgeschlagenem Repository-Aufruf.
   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            // Aktuellen Bildpfad statt einer möglicherweise veralteten Listenprojektion verwenden.
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()

            // Übliche Cleanup-Fehler dürfen eine erfolgreiche Zeilenlöschung nicht verdecken.
            // Cancellation bleibt auch nach abgeschlossener Persistenz Kontrollfluss.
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
