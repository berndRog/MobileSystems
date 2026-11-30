package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

/** Read-only display projections; failures remain observable Result values. */
interface IPersonReadModel {
   // A collection subscribes to the repository snapshot through the read model.
   fun observeListItems(): Flow<Result<List<PersonListItem>>>
}
