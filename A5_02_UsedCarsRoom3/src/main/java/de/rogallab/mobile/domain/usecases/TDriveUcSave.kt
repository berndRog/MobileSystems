package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import kotlin.time.Duration.Companion.minutes

class TDriveUcSave(
   private val _repository: ITDriveRepository,
) {
   suspend operator fun invoke(
      tDrive: TDrive,
      isNew: Boolean,
   ): Result<Unit> {
      // 1. Die Probefahrten des Fahrzeugs lesen. Scheitert das Lesen,
      //    folgt kein Write.
      val drives = _repository.findByCarId(tDrive.carId)
         .getOrElse { return Result.failure(it) }

      // 2. Die Regel prüfen. Die eigene Probefahrt zählt beim Ändern nicht.
      //    Abgeschlossene Probefahrten zählen mit.
      val isBooked = drives.any {
         it.id != tDrive.id &&
            (it.start - tDrive.start).absoluteValue <= MIN_GAP
      }
      if (isBooked) return Result.failure(CarAlreadyBookedException())

      // 3. Erst dann schreiben.
      return if (isNew) _repository.create(tDrive)
         else _repository.update(tDrive)
   }

   companion object {
      // Zwischen zwei Probefahrten eines Fahrzeugs liegen mehr als 30 Minuten.
      private val MIN_GAP = 30.minutes
   }
}
