package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Leseseite für die Tabelle Car.
// An die Screens angepasste Projektionen liefern; nicht für Schreibzugriffe verwenden.
interface ICarReadModel {

   // CarsScreen: Alle Fahrzeuge einschließlich des vollständigen Verkäufernamens.
   fun observeListItems(): Flow<Result<List<CarListItem>>>

   // TDriveScreen: Fahrzeuge für das Fahrzeug-Auswahlfeld.
   fun observeSelectItems(): Flow<Result<List<CarSelectItem>>>

   // PersonScreen (Bottom Sheet): Von einem Verkäufer angebotene Fahrzeuge.
   suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>>
}
