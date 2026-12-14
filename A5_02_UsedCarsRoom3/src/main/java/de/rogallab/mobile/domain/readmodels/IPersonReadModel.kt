package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

interface IPersonReadModel {
   // Liefert die Anzeigeprojektionen für die Personenliste.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>

   // Liefert Personen für die Verkäufer- und Fahrerauswahl.
   fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>>
}