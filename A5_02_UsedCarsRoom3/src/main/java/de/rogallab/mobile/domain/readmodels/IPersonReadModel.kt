package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

interface IPersonReadModel {
   // PeopleScreen: alle Personen für die Liste.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>

   // CarScreen (Verkäufer), TDriveScreen (Fahrer): Personen für ein Auswahlfeld.
   fun observeSelectItems(): Flow<Result<List<PersonSelectItem>>>
}