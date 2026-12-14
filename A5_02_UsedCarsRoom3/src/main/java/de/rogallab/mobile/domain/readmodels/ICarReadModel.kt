package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Leseseite für Fahrzeuge.
// Liefert Anzeigeprojektionen für die jeweiligen Screens.
interface ICarReadModel {

   // Liefert Fahrzeuge für die Liste einschließlich des Namens des Verkäufers.
   fun observeListItems(): Flow<Result<List<CarListItem>>>

   // Fahrzeuge für das Auswahlfeld der Probefahrt.
   fun observeSelectItems(): Flow<Result<List<CarSelectItem>>>

   // Liefert die Fahrzeuge eines Verkäufers für das Bottom Sheet der Person.
   suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>>
}
