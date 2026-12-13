package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.TDrive

// Schreibseite für das TDrive-Aggregat.
interface ITDriveRepository {

   // Lädt ein Aggregat zum Bearbeiten (TDriveViewModel) oder Löschen (TDriveUcDelete).
   suspend fun findById(id: String): Result<TDrive?>

   suspend fun create(tDrive: TDrive): Result<Unit>
   suspend fun update(tDrive: TDrive): Result<Unit>
   suspend fun remove(tDrive: TDrive): Result<Unit>
}
