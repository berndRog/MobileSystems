package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlin.coroutines.cancellation.CancellationException
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class CarUcDelete(
   private val _repository: ICarRepository,
   private val _imageFileStorage: IImageFileStorage,
) {

   suspend operator fun invoke(carId: String): Result<Unit> =
      resultOf(
         block = {
            val car = _repository.findById(carId).getOrThrow()
               ?: throw NoSuchElementException("Car $carId not found")

            _repository.remove(car).getOrThrow()

            // Remote-URLs gehören dem Server; nur lokale Dateien bereinigen.
            car.imagePaths.filter { it.isLocalImagePath() }.forEach { imagePath ->
               // Cleanup darf erfolgreiches Löschen im Repository nicht in einen Fehler umwandeln.
               try {
                  _imageFileStorage.deleteImageFromAppStorage(imagePath)
                     .onFailure { throwable ->
                        if (throwable is CancellationException) throw throwable
                        Alog.e(TAG, "delete local car image failed: ${throwable.message}")
                     }
               } catch (e: CancellationException) {
                  throw e
               } catch (e: Exception) {
                  Alog.e(TAG, "delete local car image failed: ${e.message}")
               }
            }
            Unit
         },
         onFinally = {}
      )

   companion object {
      private const val TAG = "<-CarUcDelete"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - UsedCarsApi besitzt persistierte Bilder und entfernt sie zusammen mit
 *   der Car. Android darf eine zurückgegebene HTTP(S)-URL nicht lokal löschen.
 *
 * - Nur falls eine Car ausnahmsweise noch auf eine lokale temporäre Datei
 *   verweist, wird diese nach erfolgreicher Serverlöschung bestmöglich bereinigt.
 *
 * Lernziele:
 *
 * - Verantwortungsgrenzen zwischen Client und Server erkennen.
 * - Ressourcen nur über den jeweils zuständigen Speichermechanismus löschen.
 * - Serverfehler von nachgelagertem lokalem Aufräumen unterscheiden.
 */
