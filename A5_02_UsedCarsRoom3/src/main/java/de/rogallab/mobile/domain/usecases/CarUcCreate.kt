package de.rogallab.mobile.domain.usecases






import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.utilities.resultOf

// Fahrzeug speichern und seine Bildsession abschließen.
// Die IImageEdit-Instanz muss dieselbe sein, die CarViewModel verwendet.
class CarUcCreate(
   private val _repository: ICarRepository,
   private val _imageEdit: IImageEdit,
) {
   suspend operator fun invoke(car: Car): Result<Unit> =
      resultOf(
         block = {
            _repository.create(car).getOrThrow()

            // Die Bildsession erst nach erfolgreicher Persistenz committen.
            // Bei Fehlern bleiben alle Bilder erhalten; Retry und Cancel bleiben möglich.
            _imageEdit.commit()
         }
      )
}
