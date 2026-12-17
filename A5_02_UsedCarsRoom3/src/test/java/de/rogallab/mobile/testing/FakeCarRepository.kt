package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository

class FakeCarRepository : ICarRepository {
   var find: suspend (String) -> Result<Car?> = { Result.success(null) }
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   var removeResult: Result<Unit> = Result.success(Unit)

   val created = mutableListOf<Car>()
   val updated = mutableListOf<Car>()
   val removed = mutableListOf<String>()

   override suspend fun findById(id: String): Result<Car?> = find(id)

   override suspend fun create(car: Car): Result<Unit> {
      if (createResult.isSuccess) created += car
      return createResult
   }

   override suspend fun update(car: Car): Result<Unit> {
      if (updateResult.isSuccess) updated += car
      return updateResult
   }

   override suspend fun remove(id: String): Result<Unit> {
      if (removeResult.isSuccess) removed += id
      return removeResult
   }
}
