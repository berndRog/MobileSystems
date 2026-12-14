package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class CarUcDelete(
   private val _repository: ICarRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   // Lädt den aktuellen Datensatz, löscht ihn und versucht danach,
   // die Bilddateien zu bereinigen.
   suspend operator fun invoke(carId: String): Result<Unit> =
      resultOf(
         block = {
            val car = _repository.findById(carId).getOrThrow()
               ?: throw NoSuchElementException("Car $carId not found")

            // ForeignKey.RESTRICT verhindert die Löschung, solange Probefahrten
            // das Fahrzeug referenzieren.
            // Die fehlgeschlagene Löschung wird als Result.failure
            // zurückgegeben. Die Bildbereinigung beginnt nicht.
            _repository.remove(car).getOrThrow()

            // Fehler aus dem Ergebnis einer Dateilöschung werden protokolliert.
            // Cancellation kann den Use Case trotz bereits gelöschter
            // Fahrzeugzeile abbrechen.
            car.imagePaths.forEach { imagePath ->
               _imageFileStorage.deleteImageFromAppStorage(imagePath)
                  .onFailure { throwable ->
                     Alog.e(TAG, "delete car image failed: ${throwable.message}")
                  }
            }
         }
      )

   companion object {
      private const val TAG = "<-CarUcDelete"
   }
}