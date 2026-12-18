package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.readmodels.*
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTDriveRepository(tDrives: List<TDrive> = emptyList()) : ITDriveRepository, ITDriveReadModel {
   val tDrivesFlow = MutableStateFlow(Result.success(tDrives))
   var removeResult: Result<Unit> = Result.success(Unit)
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   val removed = mutableListOf<TDrive>()
   val removeCalls = mutableListOf<String>()
   val created = mutableListOf<TDrive>()
   val updated = mutableListOf<TDrive>()
   val findCalls = mutableListOf<String>()
   var find: suspend (String) -> Result<TDrive?> = { id ->
      Result.success(tDrivesFlow.value.getOrDefault(emptyList()).firstOrNull { it.id == id })
   }
   override suspend fun findById(id: String): Result<TDrive?> {
      findCalls += id
      return find(id)
   }
   override suspend fun selectListItems() =
      tDrivesFlow.value.map { values -> values.map { TDriveListItem(it.id, it.personId, it.carId, it.start, it.isCompleted) } }

   override suspend fun create(value: TDrive): Result<Unit> {
      val failure = createResult.exceptionOrNull()
      if (failure is kotlin.coroutines.cancellation.CancellationException) throw failure
      if (createResult.isSuccess) created += value
      return createResult
   }
   override suspend fun update(value: TDrive): Result<Unit> {
      val failure = updateResult.exceptionOrNull()
      if (failure is kotlin.coroutines.cancellation.CancellationException) throw failure
      if (updateResult.isSuccess) updated += value
      return updateResult
   }
   override suspend fun remove(id: String): Result<Unit> {
      removeCalls += id
      val failure = removeResult.exceptionOrNull()
      if (failure is kotlin.coroutines.cancellation.CancellationException) throw failure
      if (removeResult.isSuccess) {
         val items = tDrivesFlow.value.getOrThrow()
         items.find { it.id == id }?.let(removed::add)
         tDrivesFlow.value = Result.success(items.filterNot { it.id == id })
      }
      return removeResult
   }
}
