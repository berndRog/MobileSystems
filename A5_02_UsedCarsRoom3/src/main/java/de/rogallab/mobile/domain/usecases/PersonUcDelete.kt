package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class PersonUcDelete(
   private val _repository: IPersonRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   // Zuerst wird der Datensatz gelöscht, danach kann die Bilddatei
   // bereinigt werden.
   // Bei einem Repository-Fehler bleibt damit auch die vom Datensatz
   // referenzierte Datei erhalten.
   suspend operator fun invoke(personId: String): Result<Unit> =
      resultOf(
         block = {
            val person = _repository.findById(personId).getOrThrow()
               ?: throw NoSuchElementException("Person $personId not found")

            _repository.remove(person).getOrThrow()

            // Die Zeile ist bereits gelöscht. Gewöhnliche Fehler
            // bei der Bildbereinigung werden protokolliert.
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
 * - "Person löschen" umfasst auch im UsedCars-Modul den Room-Datensatz und
 *   die zugehörige Datei im privaten App-Speicher.
 *
 * - Room schützt Personen mit verknüpften Cars oder TestDrives durch
 *   ForeignKey.RESTRICT. Schlägt das Löschen deshalb fehl, wird das weiterhin
 *   referenzierte Personenbild nicht entfernt.
 *
 * - Erst nach erfolgreicher Datenbanklöschung räumt der Use Case die Bilddatei
 *   auf. Ein gewöhnlicher Fehler bei der Bereinigung ändert nicht nachträglich
 *   das Ergebnis der bereits abgeschlossenen Personenlöschung.
 *
 * Lernziele:
 *
 * - Use Cases mit relationalen Datenbankregeln kombinieren.
 * - Die Reihenfolge nicht-atomarer Schritte anhand möglicher Fehler begründen.
 * - Referentielle Integrität und Dateiverwaltung gemeinsam berücksichtigen.
 */
