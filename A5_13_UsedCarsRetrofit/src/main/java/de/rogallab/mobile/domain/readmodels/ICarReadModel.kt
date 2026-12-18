package de.rogallab.mobile.domain.readmodels

interface ICarReadModel {
   suspend fun selectListItems(): Result<List<CarListItem>>
   suspend fun selectSelectItems(): Result<List<CarSelectItem>>
   suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>>
}
