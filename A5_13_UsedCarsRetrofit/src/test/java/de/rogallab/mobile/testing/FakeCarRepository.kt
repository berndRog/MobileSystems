package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.readmodels.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCarRepository(cars: List<Car> = emptyList()) : ICarRepository, ICarReadModel {
   val carsFlow = MutableStateFlow(Result.success(cars))
   var removeResult: Result<Unit> = Result.success(Unit)
   var createResult: Result<Unit> = Result.success(Unit)
   var updateResult: Result<Unit> = Result.success(Unit)
   val removed = mutableListOf<Car>()
   val removeCalls = mutableListOf<String>()
   val created = mutableListOf<Car>()
   val updated = mutableListOf<Car>()
   val findCalls = mutableListOf<String>()
   var find: suspend (String) -> Result<Car?> = { id ->
      Result.success(carsFlow.value.getOrDefault(emptyList()).firstOrNull { it.id == id })
   }
   override suspend fun findById(id: String): Result<Car?> {
      findCalls += id
      return find(id)
   }
   override fun observeListItems() = carsFlow.map { result ->
      result.map { values -> values.map { CarListItem(it.id, it.displayName, it.primaryImagePath, it.price, null) } }
   }
   override suspend fun create(value: Car): Result<Unit> {
      if (createResult.isSuccess) created += value
      return createResult
   }
   override suspend fun update(value: Car): Result<Unit> {
      if (updateResult.isSuccess) updated += value
      return updateResult
   }
   override suspend fun remove(id: String): Result<Unit> {
      removeCalls += id
      val failure = removeResult.exceptionOrNull()
      if (failure is kotlin.coroutines.cancellation.CancellationException) throw failure
      if (removeResult.isSuccess) {
         val items = carsFlow.value.getOrThrow()
         items.find { it.id == id }?.let(removed::add)
         carsFlow.value = Result.success(items.filterNot { it.id == id })
      }
      return removeResult
   }
   override fun observeSelectItems() = carsFlow.map { result ->
      result.map { cars -> cars.map { CarSelectItem(it.id, it.displayName) } }
   }
   override suspend fun findBySellerId(sellerId: String) =
      Result.success(carsFlow.value.getOrDefault(emptyList()).filter { it.personId == sellerId }
         .map { SellerCarItem(it.id, it.displayName, it.primaryImagePath, it.price) })
}
