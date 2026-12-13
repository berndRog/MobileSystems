package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.resultOf

class CarUcDelete(
   private val _repository: ICarRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   // Lädt das Aggregat, löscht den Datenbankeintrag und entfernt danach dessen Bilddateien.
   suspend operator fun invoke(carId: String): Result<Unit> =
      resultOf(
         block = {
            val car = _repository.findById(carId).getOrThrow()
               ?: throw NoSuchElementException("Car $carId not found")

            // ForeignKey.RESTRICT schlägt hier fehl, falls Probefahrten das Fahrzeug noch referenzieren.
            // Die Exception wird Result.failure; alle Bilder bleiben erhalten.
            _repository.remove(car).getOrThrow()

            // Cleanup darf erfolgreiches Löschen aus der Datenbank nicht in einen Fehler umwandeln.
            // deleteImageFromAppStorage liefert bereits ein Result und wirft keine Exception.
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