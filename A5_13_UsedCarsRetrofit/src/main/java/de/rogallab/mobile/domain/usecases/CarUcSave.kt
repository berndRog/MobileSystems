package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog

class CarUcSave(
   private val _carRepository: ICarRepository,
   private val _imageRepository: IImageRepository,
   private val _imageFileStorage: IImageFileStorage,
) {
   suspend operator fun invoke(
      car: Car,
      isNew: Boolean,
   ): Result<Unit> {
      // Die Uploads laufen nacheinander. map behält die Reihenfolge, das
      // erste Bild bleibt das Hauptbild. Scheitert ein Upload, endet der
      // Use Case ohne Request für das Auto.
      val imageUrls = car.imagePaths.map { path ->
         if (path.isLocalImagePath())
            _imageRepository.upload(path).getOrElse { return Result.failure(it) }
         else path
      }
      val savedCar = car.copy(imagePaths = imageUrls)
      val result =
         if (isNew) _carRepository.create(savedCar)
         else _carRepository.update(savedCar)

      // Erst nach Erfolg löschen. Sonst fehlen die Bilder beim nächsten
      // Versuch.
      result.onSuccess {
         car.imagePaths.filter { it.isLocalImagePath() }.forEach { path ->
            _imageFileStorage.deleteImageFromAppStorage(path)
               .onFailure { Alog.e("<-CarUcSave", "delete local image: ${it.message}") }
         }
      }
      return result
   }
}

/*
 * Didaktik
 * CarUcSave erweitert PersonUcSave aus A5_10 auf mehrere Bilder. Eine Liste
 * enthält URLs vom Server und Pfade neuer lokaler Dateien. Nur die lokalen
 * Dateien werden hochgeladen. Danach speichert ein Request das Auto mit
 * allen URLs.
 *
 * Scheitert ein Upload, bleibt das Formular unverändert. Ein neuer Versuch
 * lädt alle lokalen Bilder erneut hoch. Bereits hochgeladene Bilder bleiben
 * dann ungenutzt auf dem Server. Das nimmt das Projekt bewusst in Kauf.
 *
 * Lernziele
 * - Sie können mehrere Uploads der Reihe nach mit einem Request verbinden.
 * - Sie können begründen, wann lokale Dateien gelöscht werden dürfen.
 */
