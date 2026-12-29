package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCarReadModel(
   items: List<CarListItem> = emptyList(),
   private val _cars: List<CarSelectItem> = emptyList(),
) : ICarReadModel {
   val itemsFlow = MutableStateFlow(Result.success(items))

   override suspend fun selectListItems(): Result<List<CarListItem>> = itemsFlow.value
   var observations = 0
      private set
   var failingObservations = 0

   override suspend fun selectSelectItems(): Result<List<CarSelectItem>> {
      observations++
      return if (observations <= failingObservations) Result.failure(IllegalStateException("offline"))
      else Result.success(_cars)
   }

   val sellerRequests = mutableListOf<String>()
   var sellerCars: suspend () -> Result<List<SellerCarItem>> = { Result.success(emptyList()) }

   override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> {
      sellerRequests += sellerId
      return sellerCars()
   }
}
