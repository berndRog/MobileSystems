package de.rogallab.mobile.domain.readmodels

interface ITDriveReadModel {
   // Fertige Zeilen vom Server, mit den Namen von Fahrer und Auto
   suspend fun selectListItems(): Result<List<TDriveListItem>>
}
