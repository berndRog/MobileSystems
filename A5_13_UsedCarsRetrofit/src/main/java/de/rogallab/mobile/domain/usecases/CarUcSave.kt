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
      // Die Reihenfolge der Bilder bleibt beim Upload erhalten.
      val imageUrls = car.imagePaths.map { path ->
         if (path.isLocalImagePath())
            _imageRepository.upload(path).getOrElse { return Result.failure(it) }
         else path
      }
      val savedCar = car.copy(imagePaths = imageUrls)
      val result =
         if (isNew) _carRepository.create(savedCar)
         else _carRepository.update(savedCar)

      // Bei einem Fehler bleiben lokale Bilder für den nächsten Versuch erhalten.
      result.onSuccess {
         car.imagePaths.filter { it.isLocalImagePath() }.forEach { path ->
            _imageFileStorage.deleteImageFromAppStorage(path)
               .onFailure { Alog.e("<-CarUcSave", "delete local image: ${it.message}") }
         }
      }
      return result
   }
}
