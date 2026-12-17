package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Ein Lesefehler kommt als Result.failure an.
interface ICarReadModel {

   // Autos mit dem Namen des Verkäufers für die Liste
   fun observeListItems(): Flow<Result<List<CarListItem>>>

   // Autos für die Auswahl in der Probefahrt
   fun observeSelectItems(): Flow<Result<List<CarSelectItem>>>

   // Autos eines Verkäufers für das Bottom Sheet der Person
   suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>>
}
