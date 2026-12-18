package de.rogallab.mobile.domain.readmodels

interface ITDriveReadModel {
   suspend fun selectListItems(): Result<List<TDriveListItem>>
}
