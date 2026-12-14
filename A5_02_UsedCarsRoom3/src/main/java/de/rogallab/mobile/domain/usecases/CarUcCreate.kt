package de.rogallab.mobile.domain.usecases






import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.utilities.resultOf

// Speichert ein Fahrzeug und übernimmt anschließend die Bildauswahl.
// Der Use Case verwendet dieselbe IImageEdit-Instanz wie das CarViewModel.
class CarUcCreate(
   private val _repository: ICarRepository,
   private val _imageEdit: IImageEdit,
) {
   suspend operator fun invoke(car: Car): Result<Unit> =
      resultOf(
         block = {
            _repository.create(car).getOrThrow()

            // Erst nach erfolgreichem Speichern wird die aktuelle Bildauswahl
            // zum neuen Ausgangszustand der Session.
            // Scheitert die Repository-Operation, bleibt die aktuelle Auswahl
            // für Retry oder Cancel erhalten.
            _imageEdit.commit()
         }
      )
}
