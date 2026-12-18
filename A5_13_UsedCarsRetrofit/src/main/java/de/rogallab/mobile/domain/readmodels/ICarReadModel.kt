package de.rogallab.mobile.domain.readmodels

// Jeder Aufruf fragt den Server genau einmal.
interface ICarReadModel {
   // Fertige Zeilen vom Server, mit dem Namen des Verkäufers
   suspend fun selectListItems(): Result<List<CarListItem>>
   // Autos für die Auswahl in der Probefahrt
   suspend fun selectSelectItems(): Result<List<CarSelectItem>>
   // Autos eines Verkäufers für das Bottom Sheet der Person
   suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>>
}
