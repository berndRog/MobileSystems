package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository

class FakeTDriveRepository : ITDriveRepository {
   var find: suspend (String) -> Result<TDrive?> = { Result.success(null) }
   // Stored test drives for findByCarId.
   var drives: List<TDrive> = emptyList()
   var findByCarIdResult: Result<Unit> = Result.success(Unit)
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   var removeResult: Result<Unit> = Result.success(Unit)

   val created = mutableListOf<TDrive>()
   val updated = mutableListOf<TDrive>()
   val removed = mutableListOf<String>()

   override suspend fun findById(id: String): Result<TDrive?> = find(id)

   override suspend fun findByCarId(carId: String): Result<List<TDrive>> =
      findByCarIdResult.map { drives.filter { it.carId == carId } }

   override suspend fun create(tDrive: TDrive): Result<Unit> {
      if (createResult.isSuccess) created += tDrive
      return createResult
   }

   override suspend fun update(tDrive: TDrive): Result<Unit> {
      if (updateResult.isSuccess) updated += tDrive
      return updateResult
   }

   override suspend fun remove(id: String): Result<Unit> {
      if (removeResult.isSuccess) removed += id
      return removeResult
   }
}
