package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.ICarDao
import de.rogallab.mobile.data.mapping.toCar
import de.rogallab.mobile.data.mapping.toCarDto
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.domain.utilities.resultOf

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
// Die check-Funktionen erkennen einen Write ohne Wirkung.
class CarRepository(
   private val _dao: ICarDao,
) : ICarRepository {
   override suspend fun findById(id: String): Result<Car?> =
      resultOf(block = { _dao.findById(id)?.toCar() })

   override suspend fun create(car: Car): Result<Unit> =
      resultOf(block = {
         checkInserted(_dao.insert(car.toCarDto()))
      })

   override suspend fun update(car: Car): Result<Unit> =
      resultOf(block = {
         checkUpdated(_dao.update(car.toCarDto()))
      })

   // Solange es Probefahrten mit diesem Auto gibt, lehnt Room das Löschen ab.
   // Der Aufrufer erhält dann Result.failure.
   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         checkDeleted(_dao.deleteById(id))
      })
}
