package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Leseseite für Probefahrten.
// Liefert Anzeigeprojektionen für die jeweiligen Screens.
interface ITDriveReadModel {

   // Liefert Probefahrten für die Liste mit Fahrer- und Fahrzeugnamen.
   fun observeListItems(): Flow<Result<List<TDriveListItem>>>
}
