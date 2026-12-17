package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class FakeCarReadModel(
   items: List<CarListItem> = emptyList(),
   cars: List<CarSelectItem> = emptyList(),
) : ICarReadModel {
   val itemsFlow = MutableStateFlow(Result.success(items))
   val selectItems = MutableStateFlow(Result.success(cars))
   // The first select observations fail while this value is greater than zero.
   var failingObservations = 0
   var observations = 0
      private set
   var sellerCars: suspend () -> Result<List<SellerCarItem>> = { Result.success(emptyList()) }
   val sellerRequests = mutableListOf<String>()

   override fun observeListItems(): Flow<Result<List<CarListItem>>> = itemsFlow

   override fun observeSelectItems(): Flow<Result<List<CarSelectItem>>> = flow {
      observations++
      if (failingObservations-- > 0) emit(Result.failure(IllegalStateException("offline")))
      else selectItems.collect { emit(it) }
   }

   override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> {
      sellerRequests += sellerId
      return sellerCars()
   }
}
