package de.rogallab.mobile.domain.readmodels

import kotlinx.coroutines.flow.Flow

// Ein Lesefehler kommt als Result.failure im Flow an.
interface ITDriveReadModel {

   // Probefahrten mit den Namen von Fahrer und Auto
   fun observeListItems(): Flow<Result<List<TDriveListItem>>>
}
