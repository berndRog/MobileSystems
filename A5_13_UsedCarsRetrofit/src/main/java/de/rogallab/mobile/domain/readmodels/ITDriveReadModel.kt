package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Leseseite für die Tabelle TDrive.
// An die Screens angepasste Projektionen liefern; nicht für Schreibzugriffe verwenden.
interface ITDriveReadModel {

   // TDrivesScreen: alle Probefahrten einschließlich Fahrer- und Fahrzeugnamen.
   fun observeListItems(): Flow<Result<List<TDriveListItem>>>
}
