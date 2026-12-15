package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Lädt die aktuelle Person zur ID, löscht ihre Zeile und versucht anschließend,
 * die Bilddatei zu löschen. Fehlt die Zeile, schlägt die Operation fehl.
 * Fehler der Bildbereinigung werden protokolliert. Eine bereits abgeschlossene
 * Löschung bleibt bestehen. Cancellation wird weitergegeben.
 */
class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   // Zuerst wird der DAO-Löschaufruf abgeschlossen. Danach kann die Bilddatei
   // bereinigt werden.
   // Bei einem Repository-Fehler bleibt damit auch die vom Datensatz
   // referenzierte Datei erhalten.
   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            currentCoroutineContext().ensureActive()
            // Der erneute Einzelabruf liefert den aktuellen Bildpfad.
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()
            currentCoroutineContext().ensureActive()

            // Ein Löschfehler der Datei ändert das Ergebnis der bereits
            // abgeschlossenen Datenbankoperation nicht.
            // Ein Coroutine-Abbruch wird auch nach dem Löschen
            // des DAO-Aufrufs weitergegeben.
            try {
               _imageFileStorage.deleteImageFromAppStorage(person.imagePath)
                  .onFailure { throwable ->
                     if (throwable is CancellationException) throw throwable
                     Alog.e(TAG, "delete person image failed: ${throwable.message}")
                  }
            }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (exception: Exception) {
               Alog.e(TAG, "delete person image failed: ${exception.message}")
            }
            currentCoroutineContext().ensureActive()
         },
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
 * Erst nach erfolgreichem Repository-Zugriff darf die Bilddatei entfernt
 * werden. Best-Effort-Cleanup bedeutet hier: gewöhnliche Dateifehler
 * werden protokolliert, Cancellation wird trotzdem weitergegeben.
 * Datenbank und Dateisystem bilden keine gemeinsame atomare Transaktion.
 */
