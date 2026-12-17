package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.ITDriveDao
import de.rogallab.mobile.data.mapping.toTestDrive
import de.rogallab.mobile.data.mapping.toTestDriveDto
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.shared.data.local.checkDeleted
import de.rogallab.mobile.shared.data.local.checkInserted
import de.rogallab.mobile.shared.data.local.checkUpdated
import de.rogallab.mobile.shared.domain.utilities.resultOf

// resultOf liefert Fehler als Result.failure und wirft Cancellation weiter.
// Die check-Funktionen erkennen einen Write ohne Wirkung.
class TDriveRepository(
   private val _dao: ITDriveDao,
) : ITDriveRepository {
   override suspend fun findById(id: String): Result<TDrive?> =
      resultOf(block = { _dao.findById(id)?.toTestDrive() })

   override suspend fun findByCarId(carId: String): Result<List<TDrive>> =
      resultOf(block = { _dao.findByCarId(carId).map { it.toTestDrive() } })

   override suspend fun create(tDrive: TDrive): Result<Unit> =
      resultOf(block = {
         checkInserted(_dao.insert(tDrive.toTestDriveDto()))
      })

   override suspend fun update(tDrive: TDrive): Result<Unit> =
      resultOf(block = {
         checkUpdated(_dao.update(tDrive.toTestDriveDto()))
      })

   override suspend fun remove(id: String): Result<Unit> =
      resultOf(block = {
         checkDeleted(_dao.deleteById(id))
      })
}
